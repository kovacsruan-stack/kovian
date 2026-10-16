package com.kovian.api.billing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import com.stripe.model.checkout.SessionCreateParams;
import com.stripe.net.RequestOptions;
import com.stripe.net.Webhook;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.net.URI;
import java.sql.Timestamp;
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
    private static final Map<String, BigDecimal> PLAN_PRICES = Map.of(
        "STARTER", new BigDecimal("49.90"),
        "PRO", new BigDecimal("99.90"),
        "BUSINESS", new BigDecimal("199.90")
    );
    private static final Map<String, String> PLAN_NAMES = Map.of(
        "STARTER", "Starter",
        "PRO", "Pro",
        "BUSINESS", "Business"
    );
    private static final Map<String, String> PLAN_DESCRIPTIONS = Map.of(
        "STARTER", "Para organizar o essencial",
        "PRO", "Para negócios em crescimento",
        "BUSINESS", "Para operações maiores"
    );
    private static final Map<String, String> PLAN_ENTITLEMENTS = Map.of(
        "STARTER", "{\"teamMembers\":2,\"locations\":1}",
        "PRO", "{\"teamMembers\":5,\"locations\":2}",
        "BUSINESS", "{\"teamMembers\":15,\"locations\":5}"
    );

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
        @Value("${kovian.billing.stripe.prices.pro-monthly:}") String proMonthly,
        @Value("${kovian.billing.stripe.prices.business-monthly:}") String businessMonthly
    ) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
        this.objectMapper = objectMapper;
        this.stripeSecretKey = stripeSecretKey;
        this.webhookSecret = webhookSecret;
        this.publicAppUrl = publicAppUrl;
        this.priceIds = Map.of("STARTER", starterMonthly, "PRO", proMonthly, "BUSINESS", businessMonthly);
    }

    @GetMapping("/api/tenants/{tenantSlug}/saas-billing/plans")
    public List<SaasPlan> listPlans(@PathVariable String tenantSlug) {
        membership(tenantSlug);
        return List.of("STARTER", "PRO", "BUSINESS").stream()
            .map(code -> new SaasPlan(code, code, 1, PLAN_NAMES.get(code), PLAN_DESCRIPTIONS.get(code),
                PLAN_PRICES.get(code), "BRL", "month", PLAN_ENTITLEMENTS.get(code)))
            .toList();
    }

    @GetMapping("/api/tenants/{tenantSlug}/saas-billing/subscription")
    public List<SaasSubscription> listSubscriptions(@PathVariable String tenantSlug) {
        TenantMembership membership = membership(tenantSlug);
        requireBillingAdmin(membership);
        return jdbc.query("""
            SELECT id, tenant_id, plan_key, price_amount, currency, billing_interval, status,
                   current_period_start, current_period_end, cancelled_at, created_at
              FROM kovian_platform_subscriptions
             WHERE tenant_id = ?
            """, (rs, row) -> new SaasSubscription(
                rs.getObject("id", UUID.class).toString(),
                rs.getObject("tenant_id", UUID.class).toString(),
                rs.getString("plan_key"),
                rs.getString("plan_key"),
                PLAN_NAMES.getOrDefault(rs.getString("plan_key"), "KOVIAN subscription"),
                rs.getBigDecimal("price_amount"),
                rs.getString("currency").trim(),
                rs.getString("billing_interval"),
                rs.getString("status"),
                "stripe",
                timestampString(rs.getTimestamp("current_period_start")),
                timestampString(rs.getTimestamp("current_period_end")),
                timestampString(rs.getTimestamp("cancelled_at")),
                rs.getTimestamp("created_at").toInstant().toString()
            ), membership.tenantId());
    }

    @PostMapping({
        "/api/tenants/{tenantSlug}/saas-billing/checkout",
        "/api/tenants/{tenantSlug}/billing/checkout"
    })
    @Transactional
    public CheckoutResponse createCheckout(
        @PathVariable String tenantSlug,
        @Valid @RequestBody CheckoutRequest input
    ) {
        requireStripeConfiguration();
        TenantMembership membership = membership(tenantSlug);
        requireBillingAdmin(membership);
        String priceId = priceIds.get(input.planCode());
        if (priceId == null || priceId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "This subscription plan is not configured in Stripe yet.");
        }
        if (input.idempotencyKey() == null || !input.idempotencyKey().matches("[A-Za-z0-9._:-]{8,120}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid idempotency key is required.");
        }
        String currentStatus = jdbc.query("""
            SELECT status FROM kovian_platform_subscriptions WHERE tenant_id = ?
            """, rs -> rs.next() ? rs.getString(1) : null, membership.tenantId());
        if (currentStatus != null && List.of("ACTIVE", "TRIALING", "PAST_DUE", "UNPAID", "PAUSED").contains(currentStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This workspace already has a subscription. Manage its existing billing before starting another.");
        }

        String pendingKey = jdbc.query("""
            SELECT checkout_idempotency_key FROM kovian_platform_subscriptions WHERE tenant_id = ?
            """, rs -> rs.next() ? rs.getString(1) : null, membership.tenantId());
        if ("PENDING".equals(currentStatus) && pendingKey != null && !pendingKey.equals(input.idempotencyKey())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A checkout is already pending for this workspace. Retry it with the original idempotency key.");
        }

        int reserved = jdbc.update("""
            INSERT INTO kovian_platform_subscriptions
                (tenant_id, plan_key, price_amount, currency, billing_interval, checkout_idempotency_key, status)
            VALUES (?, ?, ?, 'BRL', 'month', ?, 'PENDING')
            ON CONFLICT (tenant_id) DO UPDATE SET
                plan_key = EXCLUDED.plan_key,
                price_amount = EXCLUDED.price_amount,
                currency = EXCLUDED.currency,
                billing_interval = EXCLUDED.billing_interval,
                checkout_idempotency_key = EXCLUDED.checkout_idempotency_key,
                status = 'PENDING',
                updated_at = now()
            WHERE kovian_platform_subscriptions.status NOT IN ('ACTIVE', 'TRIALING', 'PAST_DUE', 'UNPAID', 'PAUSED')
              AND (kovian_platform_subscriptions.status <> 'PENDING'
                   OR kovian_platform_subscriptions.checkout_idempotency_key IS NULL
                   OR kovian_platform_subscriptions.checkout_idempotency_key = EXCLUDED.checkout_idempotency_key)
            """, membership.tenantId(), input.planCode(), PLAN_PRICES.get(input.planCode()), input.idempotencyKey());
        if (reserved == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A checkout is already pending for this workspace. Retry it with the original idempotency key.");
        }
        UUID localSubscriptionId = jdbc.queryForObject(
            "SELECT id FROM kovian_platform_subscriptions WHERE tenant_id = ? AND checkout_idempotency_key = ?",
            UUID.class, membership.tenantId(), input.idempotencyKey());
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
                .putMetadata("plan_key", input.planCode())
                .setSubscriptionData(SessionCreateParams.SubscriptionData.builder()
                    .putMetadata("tenant_id", membership.tenantId().toString())
                    .putMetadata("tenant_slug", membership.tenantSlug())
                    .putMetadata("plan_key", input.planCode())
                    .build())
                .putExtraParam("integration_identifier", "kovian_checkout_" + randomSuffix())
                .build();
            RequestOptions options = RequestOptions.builder()
                .setIdempotencyKey(membership.tenantId() + ":" + input.idempotencyKey())
                .build();
            StripeClient stripe = new StripeClient(stripeSecretKey);
            Session session = stripe.v1().checkout().sessions().create(params, options);
            if (session.getUrl() == null || session.getUrl().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Stripe did not return a checkout URL.");
            }
            jdbc.update("""
                UPDATE kovian_platform_subscriptions
                   SET checkout_session_id = ?, updated_at = now()
                 WHERE tenant_id = ? AND checkout_idempotency_key = ?
                """, session.getId(), membership.tenantId(), input.idempotencyKey());
            return new CheckoutResponse(localSubscriptionId.toString(), input.planCode(), session.getUrl(), "PENDING");
        } catch (StripeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unable to create a checkout session. Please retry.");
        }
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
            if (signature == null || signature.isBlank()) return ResponseEntity.badRequest().build();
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
        long eventCreated = Math.max(0L, root.path("created").asLong(0L));
        switch (eventType) {
            case "checkout.session.completed" -> handleCheckoutCompleted(object, eventCreated);
            case "customer.subscription.created", "customer.subscription.updated", "customer.subscription.deleted" ->
                handleSubscriptionChanged(object, eventCreated);
            case "invoice.paid" -> updateStatusBySubscription(invoiceSubscriptionId(object), "ACTIVE", eventCreated);
            case "invoice.payment_failed" -> updateStatusBySubscription(invoiceSubscriptionId(object), "PAST_DUE", eventCreated);
            default -> { /* Unknown signed event types are recorded and safely ignored. */ }
        }
        return ResponseEntity.ok().build();
    }

    private void handleCheckoutCompleted(JsonNode session, long eventCreated) {
        UUID tenantId = uuidOrNull(session.path("metadata").path("tenant_id").asText(null));
        String planCode = session.path("metadata").path("plan_key").asText("");
        if (tenantId == null || !PLAN_PRICES.containsKey(planCode)) return;
        String customerId = extractId(session.path("customer"));
        String subscriptionId = extractId(session.path("subscription"));
        String sessionId = session.path("id").asText(null);
        jdbc.update("""
            INSERT INTO kovian_platform_subscriptions
                (tenant_id, plan_key, price_amount, currency, billing_interval, stripe_customer_id,
                 stripe_subscription_id, checkout_session_id, status, last_stripe_event_created)
            VALUES (?, ?, ?, 'BRL', 'month', ?, ?, ?, 'PENDING', ?)
            ON CONFLICT (tenant_id) DO UPDATE SET
                plan_key = EXCLUDED.plan_key,
                price_amount = EXCLUDED.price_amount,
                currency = EXCLUDED.currency,
                billing_interval = EXCLUDED.billing_interval,
                stripe_customer_id = COALESCE(EXCLUDED.stripe_customer_id, kovian_platform_subscriptions.stripe_customer_id),
                stripe_subscription_id = COALESCE(EXCLUDED.stripe_subscription_id, kovian_platform_subscriptions.stripe_subscription_id),
                checkout_session_id = COALESCE(EXCLUDED.checkout_session_id, kovian_platform_subscriptions.checkout_session_id),
                status = CASE
                    WHEN kovian_platform_subscriptions.status IN ('ACTIVE', 'TRIALING', 'PAST_DUE', 'UNPAID', 'CANCELED', 'PAUSED')
                    THEN kovian_platform_subscriptions.status ELSE 'PENDING' END,
                last_stripe_event_created = EXCLUDED.last_stripe_event_created,
                updated_at = now()
            WHERE EXCLUDED.last_stripe_event_created >= kovian_platform_subscriptions.last_stripe_event_created
            """, tenantId, planCode, PLAN_PRICES.get(planCode), customerId, subscriptionId, sessionId, eventCreated);
    }

    private void handleSubscriptionChanged(JsonNode subscription, long eventCreated) {
        UUID tenantId = uuidOrNull(subscription.path("metadata").path("tenant_id").asText(null));
        String planCode = subscription.path("metadata").path("plan_key").asText("");
        String subscriptionId = subscription.path("id").asText(null);
        if (tenantId == null || !PLAN_PRICES.containsKey(planCode) || subscriptionId == null || subscriptionId.isBlank()) return;
        String customerId = extractId(subscription.path("customer"));
        String status = normalizeSubscriptionStatus(subscription.path("status").asText(""));
        Timestamp periodStart = timestampFromEpoch(periodField(subscription, "current_period_start"));
        Timestamp periodEnd = timestampFromEpoch(periodField(subscription, "current_period_end"));
        Timestamp cancelledAt = timestampFromEpoch(subscription.path("canceled_at"));
        jdbc.update("""
            INSERT INTO kovian_platform_subscriptions
                (tenant_id, plan_key, price_amount, currency, billing_interval, stripe_customer_id,
                 stripe_subscription_id, status, current_period_start, current_period_end, cancelled_at, last_stripe_event_created)
            VALUES (?, ?, ?, 'BRL', 'month', ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (tenant_id) DO UPDATE SET
                plan_key = EXCLUDED.plan_key,
                price_amount = EXCLUDED.price_amount,
                currency = EXCLUDED.currency,
                billing_interval = EXCLUDED.billing_interval,
                stripe_customer_id = COALESCE(EXCLUDED.stripe_customer_id, kovian_platform_subscriptions.stripe_customer_id),
                stripe_subscription_id = EXCLUDED.stripe_subscription_id,
                status = EXCLUDED.status,
                current_period_start = EXCLUDED.current_period_start,
                current_period_end = EXCLUDED.current_period_end,
                cancelled_at = EXCLUDED.cancelled_at,
                last_stripe_event_created = EXCLUDED.last_stripe_event_created,
                updated_at = now()
            WHERE EXCLUDED.last_stripe_event_created >= kovian_platform_subscriptions.last_stripe_event_created
            """, tenantId, planCode, PLAN_PRICES.get(planCode), customerId, subscriptionId, status,
            periodStart, periodEnd, cancelledAt, eventCreated);
    }

    private void updateStatusBySubscription(String subscriptionId, String status, long eventCreated) {
        if (subscriptionId == null || subscriptionId.isBlank()) return;
        jdbc.update("""
            UPDATE kovian_platform_subscriptions
               SET status = ?, cancelled_at = CASE WHEN ? = 'CANCELED' THEN now() ELSE cancelled_at END,
                   last_stripe_event_created = ?, updated_at = now()
             WHERE stripe_subscription_id = ? AND ? >= last_stripe_event_created AND status <> 'CANCELED'
            """, status, status, eventCreated, subscriptionId, eventCreated);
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

    private void requireStripeConfiguration() {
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

    private static String invoiceSubscriptionId(JsonNode invoice) {
        String direct = extractId(invoice.path("subscription"));
        return direct != null ? direct : extractId(invoice.path("parent").path("subscription_details").path("subscription"));
    }

    private static JsonNode periodField(JsonNode subscription, String field) {
        JsonNode topLevel = subscription.path(field);
        if (!topLevel.isMissingNode() && !topLevel.isNull()) return topLevel;
        return subscription.path("items").path("data").path(0).path(field);
    }

    private static Timestamp timestampFromEpoch(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull() || !node.canConvertToLong() || node.asLong() <= 0) return null;
        return new Timestamp(node.asLong() * 1000L);
    }

    private static String timestampString(Timestamp value) {
        return value == null ? null : value.toInstant().toString();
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
        @NotBlank @Pattern(regexp = "STARTER|PRO|BUSINESS") String planCode,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9._:-]{8,120}") String idempotencyKey
    ) {}
    public record CheckoutResponse(String subscriptionId, String planCode, String checkoutUrl, String status) {}
    public record SaasPlan(String id, String code, int version, String displayName, String description,
                           BigDecimal priceAmount, String currency, String billingInterval, String entitlements) {}
    public record SaasSubscription(String id, String tenantId, String planId, String planCode, String planName,
                                   BigDecimal priceAmount, String currency, String billingInterval, String status,
                                   String billingProvider, String currentPeriodStart, String currentPeriodEnd,
                                   String cancelledAt, String createdAt) {}
}
