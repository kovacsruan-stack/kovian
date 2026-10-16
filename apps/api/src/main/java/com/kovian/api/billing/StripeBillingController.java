package com.kovian.api.billing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import com.stripe.model.checkout.SessionCreateParams;
import com.stripe.net.RequestOptions;
import com.stripe.net.Webhook;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Platform-level KOVIAN subscription billing. This is deliberately separate
 * from each tenant's business finance and never accepts a client-supplied Price ID.
 */
@RestController
public class StripeBillingController {
    private static final List<String> BILLING_ADMINS = List.of("OWNER", "ADMIN");

    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;
    private final ObjectMapper objectMapper;
    private final String stripeSecretKey;
    private final String webhookSecret;
    private final String publicAppUrl;
    private final Map<String, String> priceIds;

    public StripeBillingController(
        JdbcTemplate jdbc,
        TenantAccessService tenantAccess,
        ObjectMapper objectMapper,
        @Value("${kovian.billing.stripe.secret-key:}") String stripeSecretKey,
        @Value("${kovian.billing.stripe.webhook-secret:}") String webhookSecret,
        @Value("${kovian.billing.stripe.public-app-url:}") String publicAppUrl,
        @Value("${kovian.billing.stripe.prices.starter-monthly:}") String starterMonthly,
        @Value("${kovian.billing.stripe.prices.starter-annual:}") String starterAnnual,
        @Value("${kovian.billing.stripe.prices.pro-monthly:}") String proMonthly,
        @Value("${kovian.billing.stripe.prices.pro-annual:}") String proAnnual,
        @Value("${kovian.billing.stripe.prices.business-monthly:}") String businessMonthly,
        @Value("${kovian.billing.stripe.prices.business-annual:}") String businessAnnual
    ) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
        this.objectMapper = objectMapper;
        this.stripeSecretKey = stripeSecretKey;
        this.webhookSecret = webhookSecret;
        this.publicAppUrl = publicAppUrl;
        this.priceIds = Map.of(
            "STARTER_MONTHLY", starterMonthly,
            "STARTER_ANNUAL", starterAnnual,
            "PRO_MONTHLY", proMonthly,
            "PRO_ANNUAL", proAnnual,
            "BUSINESS_MONTHLY", businessMonthly,
            "BUSINESS_ANNUAL", businessAnnual
        );
    }

    @PostMapping("/api/tenants/{tenantSlug}/billing/checkout")
    public CheckoutResponse createCheckout(
        @PathVariable String tenantSlug,
        @Valid @RequestBody CheckoutRequest input,
        @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey
    ) {
        requireStripeConfiguration(false);
        TenantMembership membership = membership(tenantSlug);
        requireBillingAdmin(membership);
        String priceId = priceIds.get(input.planKey());
        if (priceId == null || priceId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "This subscription plan is not configured yet.");
        }
        if (idempotencyKey == null || !idempotencyKey.matches("[A-Za-z0-9._:-]{8,160}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid Idempotency-Key header is required.");
        }
        URI appUri = validatedAppUri();
        String baseUrl = appUri.toString().replaceAll("/+$", "");
        String successUrl = baseUrl + "/billing/success?session_id={CHECKOUT_SESSION_ID}";
        String cancelUrl = baseUrl + "/pricing";

        try {
            SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.SUBSCRIPTION)
                .setClientReferenceId(membership.tenantId().toString())
                .addLineItem(SessionCreateParams.LineItem.builder().setPrice(priceId).setQuantity(1L).build())
                .setSuccessUrl(successUrl)
                .setCancelUrl(cancelUrl)
                .putMetadata("tenant_id", membership.tenantId().toString())
                .putMetadata("tenant_slug", membership.tenantSlug())
                .putMetadata("plan_key", input.planKey())
                .setSubscriptionData(SessionCreateParams.SubscriptionData.builder()
                    .putMetadata("tenant_id", membership.tenantId().toString())
                    .putMetadata("tenant_slug", membership.tenantSlug())
                    .putMetadata("plan_key", input.planKey())
                    .build())
                .putExtraParam("integration_identifier", "kovian_checkout_" + randomSuffix())
                .build();
            RequestOptions options = RequestOptions.builder()
                .setIdempotencyKey(membership.tenantId() + ":" + idempotencyKey)
                .build();
            StripeClient stripe = new StripeClient(stripeSecretKey);
            Session session = stripe.v1().checkout().sessions().create(params, options);
            if (session.getUrl() == null || session.getUrl().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Stripe did not return a checkout URL.");
            }
            return new CheckoutResponse(session.getId(), session.getUrl(), input.planKey());
        } catch (StripeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to create a checkout session. Please retry.");
        }
    }

    @GetMapping("/api/tenants/{tenantSlug}/billing/subscription")
    public SubscriptionView getSubscription(@PathVariable String tenantSlug) {
        TenantMembership membership = membership(tenantSlug);
        requireBillingAdmin(membership);
        return jdbc.query("""
            SELECT plan_key, status, updated_at
              FROM kovian_platform_subscriptions
             WHERE tenant_id = ?
            """, (rs, row) -> new SubscriptionView(
                rs.getString("plan_key"), rs.getString("status"), rs.getTimestamp("updated_at").toInstant().toString()
            ), membership.tenantId()).stream().findFirst()
            .orElse(new SubscriptionView(null, "NONE", null));
    }

    /** Stripe signature verification is the authorization boundary for this public endpoint. */
    @PostMapping("/api/billing/stripe/webhook")
    @Transactional
    public ResponseEntity<Void> receiveWebhook(
        @RequestBody String payload,
        @RequestHeader(name = "Stripe-Signature", required = false) String signature
    ) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Stripe webhook is not configured.");
        }
        final Event event;
        final JsonNode root;
        try {
            if (signature == null || signature.isBlank()) {
                return ResponseEntity.badRequest().build();
            }
            event = Webhook.constructEvent(payload, signature, webhookSecret);
            root = objectMapper.readTree(payload);
        } catch (Exception invalidWebhook) {
            return ResponseEntity.badRequest().build();
        }

        String eventId = event.getId();
        String eventType = event.getType();
        if (eventId == null || eventId.isBlank() || eventType == null || eventType.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        int inserted = jdbc.update("""
            INSERT INTO kovian_stripe_webhook_events (stripe_event_id, event_type)
            VALUES (?, ?)
            ON CONFLICT (stripe_event_id) DO NOTHING
            """, eventId, eventType);
        if (inserted == 0) return ResponseEntity.ok().build();

        JsonNode object = root.path("data").path("object");
        switch (eventType) {
            case "checkout.session.completed" -> handleCheckoutCompleted(object);
            case "customer.subscription.created", "customer.subscription.updated", "customer.subscription.deleted" ->
                handleSubscriptionChanged(object);
            case "invoice.paid" -> updateStatusBySubscription(extractId(object.path("subscription")), "ACTIVE");
            case "invoice.payment_failed" -> updateStatusBySubscription(extractId(object.path("subscription")), "PAST_DUE");
            default -> { /* Unknown signed event types are recorded and safely ignored. */ }
        }
        return ResponseEntity.ok().build();
    }

    private void handleCheckoutCompleted(JsonNode session) {
        UUID tenantId = uuidOrNull(session.path("metadata").path("tenant_id").asText(null));
        String planKey = session.path("metadata").path("plan_key").asText("");
        if (tenantId == null || !priceIds.containsKey(planKey)) return;
        String customerId = extractId(session.path("customer"));
        String subscriptionId = extractId(session.path("subscription"));
        String sessionId = session.path("id").asText(null);
        jdbc.update("""
            INSERT INTO kovian_platform_subscriptions
                (tenant_id, plan_key, stripe_customer_id, stripe_subscription_id, checkout_session_id, status)
            VALUES (?, ?, ?, ?, ?, 'PENDING')
            ON CONFLICT (tenant_id) DO UPDATE SET
                plan_key = EXCLUDED.plan_key,
                stripe_customer_id = COALESCE(EXCLUDED.stripe_customer_id, kovian_platform_subscriptions.stripe_customer_id),
                stripe_subscription_id = COALESCE(EXCLUDED.stripe_subscription_id, kovian_platform_subscriptions.stripe_subscription_id),
                checkout_session_id = COALESCE(EXCLUDED.checkout_session_id, kovian_platform_subscriptions.checkout_session_id),
                status = CASE
                    WHEN kovian_platform_subscriptions.status IN ('ACTIVE', 'TRIALING', 'PAST_DUE', 'UNPAID', 'CANCELED', 'PAUSED')
                    THEN kovian_platform_subscriptions.status ELSE 'PENDING' END,
                updated_at = now()
            """, tenantId, planKey, customerId, subscriptionId, sessionId);
    }

    private void handleSubscriptionChanged(JsonNode subscription) {
        UUID tenantId = uuidOrNull(subscription.path("metadata").path("tenant_id").asText(null));
        String planKey = subscription.path("metadata").path("plan_key").asText("");
        String subscriptionId = subscription.path("id").asText(null);
        if (tenantId == null || !priceIds.containsKey(planKey) || subscriptionId == null || subscriptionId.isBlank()) return;
        String customerId = extractId(subscription.path("customer"));
        String status = normalizeSubscriptionStatus(subscription.path("status").asText(""));
        jdbc.update("""
            INSERT INTO kovian_platform_subscriptions
                (tenant_id, plan_key, stripe_customer_id, stripe_subscription_id, status)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT (tenant_id) DO UPDATE SET
                plan_key = EXCLUDED.plan_key,
                stripe_customer_id = COALESCE(EXCLUDED.stripe_customer_id, kovian_platform_subscriptions.stripe_customer_id),
                stripe_subscription_id = EXCLUDED.stripe_subscription_id,
                status = EXCLUDED.status,
                updated_at = now()
            """, tenantId, planKey, customerId, subscriptionId, status);
    }

    private void updateStatusBySubscription(String subscriptionId, String status) {
        if (subscriptionId == null || subscriptionId.isBlank()) return;
        jdbc.update("""
            UPDATE kovian_platform_subscriptions
               SET status = ?, updated_at = now()
             WHERE stripe_subscription_id = ?
            """, status, subscriptionId);
    }

    private TenantMembership membership(String tenantSlug) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            throw new AccessDeniedException("Validated bearer identity is required.");
        }
        return tenantAccess.resolveActiveMembership(jwtAuthentication, tenantSlug);
    }

    private static void requireBillingAdmin(TenantMembership membership) {
        if (!BILLING_ADMINS.contains(membership.role())) {
            throw new AccessDeniedException("Only workspace owners or admins can manage the KOVIAN subscription.");
        }
    }

    private void requireStripeConfiguration(boolean webhook) {
        if (stripeSecretKey == null || stripeSecretKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Stripe billing is not configured.");
        }
        // This branch is deliberately sandbox-only; live keys must never start checkout here.
        if (!stripeSecretKey.startsWith("sk_test_") && !stripeSecretKey.startsWith("rk_test_")) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Only Stripe test-mode keys are accepted by this build.");
        }
    }

    private URI validatedAppUri() {
        try {
            URI uri = URI.create(publicAppUrl);
            boolean localHttp = "http".equalsIgnoreCase(uri.getScheme())
                && ("localhost".equalsIgnoreCase(uri.getHost()) || "127.0.0.1".equals(uri.getHost()));
            if (uri.getHost() == null || !("https".equalsIgnoreCase(uri.getScheme()) || localHttp)
                || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null) {
                throw new IllegalArgumentException("Invalid public app URL");
            }
            return uri;
        } catch (RuntimeException invalidUrl) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "A valid HTTPS public app URL must be configured.");
        }
    }

    private static String normalizeSubscriptionStatus(String value) {
        return switch (value) {
            case "trialing" -> "TRIALING";
            case "active" -> "ACTIVE";
            case "past_due" -> "PAST_DUE";
            case "unpaid" -> "UNPAID";
            case "canceled" -> "CANCELED";
            case "incomplete" -> "INCOMPLETE";
            case "incomplete_expired" -> "INCOMPLETE_EXPIRED";
            case "paused" -> "PAUSED";
            default -> "INCOMPLETE";
        };
    }

    private static UUID uuidOrNull(String value) {
        try { return value == null ? null : UUID.fromString(value); }
        catch (IllegalArgumentException invalid) { return null; }
    }

    private static String extractId(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) return null;
        if (node.isTextual()) return node.asText();
        String id = node.path("id").asText(null);
        return id == null || id.isBlank() ? null : id;
    }

    private static String randomSuffix() {
        String alphabet = "abcdefghijklmnopqrstuvwxyz";
        java.security.SecureRandom random = new java.security.SecureRandom();
        StringBuilder suffix = new StringBuilder(8);
        for (int i = 0; i < 8; i++) suffix.append(alphabet.charAt(random.nextInt(alphabet.length())));
        return suffix.toString();
    }

    public record CheckoutRequest(
        @NotBlank @Pattern(regexp = "STARTER_MONTHLY|STARTER_ANNUAL|PRO_MONTHLY|PRO_ANNUAL|BUSINESS_MONTHLY|BUSINESS_ANNUAL")
        String planKey
    ) {}
    public record CheckoutResponse(String sessionId, String checkoutUrl, String planKey) {}
    public record SubscriptionView(String planKey, String status, String updatedAt) {}
}
