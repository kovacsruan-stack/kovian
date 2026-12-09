package com.kovian.api.billing;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import com.kovian.api.tenant.TenantScoped;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** KOVIAN platform subscriptions stay separate from each tenant's business finance ledger. */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/saas-billing")
public class SaasBillingController {
    private static final Set<String> ADMIN_ROLES = Set.of("OWNER", "ADMIN");
    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;
    private final HttpClient billingHttp = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    @Autowired private ObjectMapper objectMapper;
    @Value("${kovian.billing.mercadopago.access-token:}") private String mercadoPagoAccessToken;
    @Value("${kovian.billing.mercadopago.webhook-secret:}") private String mercadoPagoWebhookSecret;
    @Value("${kovian.billing.return-url:}") private String billingReturnUrl;
    public SaasBillingController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc; this.tenantAccess = tenantAccess;
    }

    @GetMapping("/plans")
    @com.kovian.api.tenant.TenantScoped
    public List<PlanView> plans(@CurrentSecurityContext(expression="authentication") JwtAuthenticationToken auth,
                                @PathVariable String tenantSlug) {
        tenantAccess.resolveActiveMembership(auth, tenantSlug);
        return jdbc.query("""
            SELECT DISTINCT ON (code) id, code, version, display_name, description,
            price_amount, currency, billing_interval, entitlements::text AS entitlements FROM saas_plans
            WHERE active = TRUE ORDER BY code, version DESC""", (rs,row) -> new PlanView(
            rs.getObject("id", UUID.class), rs.getString("code"), rs.getInt("version"), rs.getString("display_name"),
            rs.getString("description"), rs.getBigDecimal("price_amount"), rs.getString("currency").trim(),
            rs.getString("billing_interval"), rs.getString("entitlements")));
    }

    @GetMapping("/subscription")
    @com.kovian.api.tenant.TenantScoped
    public List<SubscriptionView> current(@CurrentSecurityContext(expression="authentication") JwtAuthenticationToken auth,
                                          @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        return jdbc.query(subscriptionSql() + " WHERE s.tenant_id = ? AND s.status <> 'CANCELLED' ORDER BY s.created_at DESC LIMIT 1",
            SaasBillingController::mapSubscription, tenant.tenantId());
    }

    @PostMapping("/subscription")
    @com.kovian.api.tenant.TenantScoped
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public SubscriptionView startSubscription(@CurrentSecurityContext(expression="authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug, @Valid @RequestBody SubscribeRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        if (!ADMIN_ROLES.contains(tenant.role())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,
            "Only owners and administrators can manage the SaaS subscription");
        String code = request.planCode().trim().toUpperCase(Locale.ROOT);
        String key = request.idempotencyKey().trim();
        if (key.isEmpty() || key.length() > 120) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid idempotency key");
        jdbc.queryForObject("SELECT id FROM tenants WHERE id = ? FOR UPDATE", UUID.class, tenant.tenantId());
        List<SubscriptionView> replay = jdbc.query(subscriptionSql() + " WHERE s.tenant_id = ? AND s.idempotency_key = ?",
            SaasBillingController::mapSubscription, tenant.tenantId(), key);
        if (!replay.isEmpty()) {
            String existingHash = jdbc.queryForObject("SELECT request_hash FROM saas_subscriptions WHERE tenant_id=? AND idempotency_key=?",
                String.class, tenant.tenantId(), key);
            if (!sha256(code).equals(existingHash)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key used for another plan");
            return replay.get(0);
        }
        PlanView plan = jdbc.query("""
            SELECT id, code, version, display_name, description, price_amount, currency,
            billing_interval, entitlements::text AS entitlements FROM saas_plans WHERE active=TRUE AND code=?
            ORDER BY version DESC LIMIT 1""", (rs,row) -> new PlanView(rs.getObject("id", UUID.class), rs.getString("code"),
            rs.getInt("version"), rs.getString("display_name"), rs.getString("description"), rs.getBigDecimal("price_amount"),
            rs.getString("currency").trim(), rs.getString("billing_interval"), rs.getString("entitlements")), code)
            .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan not found"));
        if (plan.priceAmount().compareTo(BigDecimal.ZERO) > 0) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
            "Paid checkout is not enabled yet; no charge was attempted");
        List<SubscriptionView> active = jdbc.query(subscriptionSql() + " WHERE s.tenant_id=? AND s.status <> 'CANCELLED' FOR UPDATE",
            SaasBillingController::mapSubscription, tenant.tenantId());
        if (!active.isEmpty()) {
            if (active.get(0).planId().equals(plan.id())) return active.get(0);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Workspace already has an active SaaS subscription");
        }
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO saas_subscriptions (id,tenant_id,plan_id,status,idempotency_key,request_hash) VALUES (?,?,?,'ACTIVE',?,?)",
            id, tenant.tenantId(), plan.id(), key, sha256(code));
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id,actor_membership_id,action,resource_type,resource_id,metadata)
            VALUES (?,?,'SAAS_SUBSCRIPTION_STARTED','SAAS_SUBSCRIPTION',?,CAST(? AS jsonb))""",
            tenant.tenantId(), tenant.membershipId(), id, "{\"planCode\":\"" + plan.code() + "\"}");
        return jdbc.query(subscriptionSql() + " WHERE s.tenant_id=? AND s.id=?", SaasBillingController::mapSubscription, tenant.tenantId(), id).get(0);
    }

    @DeleteMapping("/subscription")
    @com.kovian.api.tenant.TenantScoped
    @Transactional
    public SubscriptionView cancelFreeSubscription(@CurrentSecurityContext(expression="authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        if (!ADMIN_ROLES.contains(tenant.role())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,
            "Only owners and administrators can manage the SaaS subscription");
        jdbc.queryForObject("SELECT id FROM tenants WHERE id = ? FOR UPDATE", UUID.class, tenant.tenantId());
        List<SubscriptionView> current = jdbc.query(subscriptionSql() + " WHERE s.tenant_id=? AND s.status <> 'CANCELLED' FOR UPDATE",
            SaasBillingController::mapSubscription, tenant.tenantId());
        if (current.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No active SaaS subscription exists");
        SubscriptionView subscription = current.get(0);
        if ("MERCADO_PAGO".equals(subscription.billingProvider())) {
            if (mercadoPagoAccessToken == null || mercadoPagoAccessToken.isBlank()) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Payment provider is not configured");
            }
            String providerId = jdbc.queryForObject(
                "SELECT provider_subscription_id FROM saas_subscriptions WHERE tenant_id=? AND id=?",
                String.class, tenant.tenantId(), subscription.id());
            JsonNode providerResult = mercadoPagoRequest("PUT", "/preapproval/" + providerId,
                Map.of("status", (Object) "cancelled"), sha256("cancel:" + tenant.tenantId() + ":" + subscription.id()));
            if (!"cancelled".equalsIgnoreCase(providerResult.path("status").asText(""))) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The provider did not confirm subscription cancellation");
            }
        } else if (subscription.priceAmount().compareTo(BigDecimal.ZERO) > 0 || subscription.billingProvider() != null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "This subscription cannot be cancelled automatically");
        }
        jdbc.update("UPDATE saas_subscriptions SET status='CANCELLED', cancelled_at=now(), updated_at=now() WHERE tenant_id=? AND id=? AND status <> 'CANCELLED'",
            tenant.tenantId(), subscription.id());
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'SAAS_SUBSCRIPTION_CANCELLED', 'SAAS_SUBSCRIPTION', ?, CAST(? AS jsonb))
            """, tenant.tenantId(), tenant.membershipId(), subscription.id(), "{\"planCode\":\"" + subscription.planCode() + "\"}");
        return jdbc.query(subscriptionSql() + " WHERE s.tenant_id=? AND s.id=?", SaasBillingController::mapSubscription,
            tenant.tenantId(), subscription.id()).get(0);
    }

    @PostMapping("/checkout")
    @com.kovian.api.tenant.TenantScoped
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CheckoutView createPaidCheckout(
            @CurrentSecurityContext(expression="authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug, @Valid @RequestBody CheckoutRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        if (!ADMIN_ROLES.contains(tenant.role())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,
            "Only owners and administrators can manage the SaaS subscription");
        String email = auth.getToken().getClaimAsString("email");
        Object emailVerified = auth.getToken().getClaims().get("email_verified");
        boolean verifiedEmail = Boolean.TRUE.equals(emailVerified) || "true".equalsIgnoreCase(String.valueOf(emailVerified));
        if (email == null || email.isBlank() || !verifiedEmail) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A verified account email is required to start checkout");
        }
        if (mercadoPagoAccessToken == null || mercadoPagoAccessToken.isBlank()
                || mercadoPagoWebhookSecret == null || mercadoPagoWebhookSecret.isBlank()
                || billingReturnUrl == null || billingReturnUrl.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Paid checkout is not configured. No charge was attempted");
        }
        validateBillingReturnUrl();
        String code = request.planCode().trim().toUpperCase(Locale.ROOT);
        String key = request.idempotencyKey().trim();
        String requestHash = sha256(code);
        jdbc.queryForObject("SELECT id FROM tenants WHERE id = ? FOR UPDATE", UUID.class, tenant.tenantId());

        List<ExistingCheckout> previous = jdbc.query("""
            SELECT id, plan_id, status, billing_provider, provider_subscription_id, request_hash
            FROM saas_subscriptions WHERE tenant_id=? AND idempotency_key=?
            """, (rs, row) -> new ExistingCheckout(rs.getObject("id", UUID.class),
                rs.getObject("plan_id", UUID.class), rs.getString("status"), rs.getString("billing_provider"),
                rs.getString("provider_subscription_id"), rs.getString("request_hash")), tenant.tenantId(), key);
        if (!previous.isEmpty()) {
            ExistingCheckout old = previous.get(0);
            if (!requestHash.equals(old.requestHash()) || !"MERCADO_PAGO".equals(old.billingProvider())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key was already used for a different request");
            }
            if (!"PENDING".equals(old.status())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This checkout has already been resolved");
            }
            JsonNode provider = mercadoPagoRequest("GET", "/preapproval/" + old.providerSubscriptionId(), null,
                sha256(tenant.tenantId() + ":" + key));
            String checkoutUrl = trustedCheckoutUrl(provider.path("init_point").asText(""));
            if (checkoutUrl.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "The payment provider did not return a checkout URL");
            return new CheckoutView(old.id(), code, checkoutUrl, "PENDING_PAYMENT");
        }

        PlanView plan = jdbc.query("""
            SELECT id, code, version, display_name, description, price_amount, currency,
                   billing_interval, entitlements::text AS entitlements
            FROM saas_plans WHERE active=TRUE AND code=? ORDER BY version DESC LIMIT 1
            """, (rs, row) -> new PlanView(rs.getObject("id", UUID.class), rs.getString("code"),
                rs.getInt("version"), rs.getString("display_name"), rs.getString("description"),
                rs.getBigDecimal("price_amount"), rs.getString("currency").trim(), rs.getString("billing_interval"),
                rs.getString("entitlements")), code).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Active plan not found"));
        if (plan.priceAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use the free-plan activation flow for zero-price plans");
        }
        if (plan.priceAmount().stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Plan price must use at most two decimal places");
        }
        if (!"BRL".equalsIgnoreCase(plan.currency())
                || !Set.of("MONTHLY", "YEARLY").contains(plan.billingInterval())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mercado Pago checkout currently supports BRL monthly or yearly plans only");
        }

        List<SubscriptionView> active = jdbc.query(subscriptionSql()
                + " WHERE s.tenant_id=? AND s.status <> 'CANCELLED' FOR UPDATE",
            SaasBillingController::mapSubscription, tenant.tenantId());
        if (!active.isEmpty()) {
            SubscriptionView current = active.get(0);
            if ("PENDING".equals(current.status()) && current.planCode().equals(plan.code())) {
                String providerId = jdbc.queryForObject("SELECT provider_subscription_id FROM saas_subscriptions WHERE tenant_id=? AND id=?",
                    String.class, tenant.tenantId(), current.id());
                JsonNode provider = mercadoPagoRequest("GET", "/preapproval/" + providerId, null, sha256(tenant.tenantId() + ":" + current.id()));
                String checkoutUrl = trustedCheckoutUrl(provider.path("init_point").asText(""));
                if (checkoutUrl.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The payment provider did not return a checkout URL");
                return new CheckoutView(current.id(), plan.code(), checkoutUrl, "PENDING_PAYMENT");
            }
            if (current.priceAmount().compareTo(BigDecimal.ZERO) > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A subscription already exists for this workspace; cancel or resolve it before starting another");
            }
        }

        UUID subscriptionId = UUID.nameUUIDFromBytes((tenant.tenantId() + ":" + key).getBytes(StandardCharsets.UTF_8));
        Map<String, Object> autoRecurring = new HashMap<>();
        autoRecurring.put("frequency", "YEARLY".equals(plan.billingInterval()) ? 12 : 1);
        autoRecurring.put("frequency_type", "months");
        autoRecurring.put("transaction_amount", plan.priceAmount().doubleValue());
        autoRecurring.put("currency_id", plan.currency());
        Map<String, Object> providerRequest = new HashMap<>();
        providerRequest.put("reason", "KOVIAN " + plan.displayName());
        providerRequest.put("external_reference", subscriptionId.toString());
        providerRequest.put("payer_email", email.trim());
        providerRequest.put("back_url", billingReturnUrl.trim());
        providerRequest.put("auto_recurring", autoRecurring);
        JsonNode providerResponse = mercadoPagoRequest("POST", "/preapproval", providerRequest,
            sha256(tenant.tenantId() + ":" + key));
        String providerSubscriptionId = providerResponse.path("id").asText("");
        String checkoutUrl = trustedCheckoutUrl(providerResponse.path("init_point").asText(""));
        if (providerSubscriptionId.isBlank() || checkoutUrl.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "The payment provider did not return a valid subscription checkout");
        }

        jdbc.update("""
            UPDATE saas_subscriptions SET status='CANCELLED', cancelled_at=now(), updated_at=now()
            WHERE tenant_id=? AND status <> 'CANCELLED'
              AND plan_id IN (SELECT id FROM saas_plans WHERE price_amount=0)
            """, tenant.tenantId());
        jdbc.update("""
            INSERT INTO saas_subscriptions
                (id, tenant_id, plan_id, status, idempotency_key, request_hash,
                 billing_provider, provider_subscription_id)
            VALUES (?, ?, ?, 'PENDING', ?, ?, 'MERCADO_PAGO', ?)
            """, subscriptionId, tenant.tenantId(), plan.id(), key, requestHash, providerSubscriptionId);
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'SAAS_CHECKOUT_CREATED', 'SAAS_SUBSCRIPTION', ?, CAST(? AS jsonb))
            """, tenant.tenantId(), tenant.membershipId(), subscriptionId,
            "{\"planCode\":\"" + plan.code() + "\",\"provider\":\"MERCADO_PAGO\"}");
        return new CheckoutView(subscriptionId, plan.code(), checkoutUrl, "PENDING_PAYMENT");
    }

    /**
     * Public provider callback. The tenant slug is deliberately not used for authorization or
     * tenant selection; a valid signature and a provider-fetched payment determine the tenant.
     */
    @PostMapping(value = "/webhook", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.OK)
    @Transactional
    public Map<String, String> mercadoPagoWebhook(
            @PathVariable String tenantSlug,
            @RequestHeader(name = "x-signature", required = false) String signature,
            @RequestHeader(name = "x-request-id", required = false) String requestId,
            @RequestParam(name = "data.id", required = false) String queryDataId,
            @RequestParam(name = "topic", required = false) String queryTopic,
            @RequestBody String rawBody) {
        if (mercadoPagoWebhookSecret == null || mercadoPagoWebhookSecret.isBlank()
                || mercadoPagoAccessToken == null || mercadoPagoAccessToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Payment webhook is not configured");
        }
        final JsonNode notification;
        try { notification = objectMapper.readTree(rawBody); }
        catch (Exception invalidJson) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid provider notification"); }
        if (notification == null || !notification.isObject()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid provider notification");
        String dataId = queryDataId;
        if (dataId == null || dataId.isBlank()) dataId = notification.path("data").path("id").asText("");
        if (dataId.isBlank() || !dataId.matches("[A-Za-z0-9_-]{1,100}") || !validMercadoPagoSignature(signature, requestId, dataId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid payment provider signature");
        }
        String type = notification.path("type").asText("");
        if (type.isBlank()) type = notification.path("topic").asText(queryTopic == null ? "" : queryTopic);
        String eventId = notification.path("id").asText("");
        if (eventId.isBlank()) eventId = "notification:" + type + ":" + dataId + ":" + signatureTimestamp(signature);
        if (eventId.length() > 200) eventId = sha256(eventId);

        String normalizedType = type.toLowerCase(Locale.ROOT);
        if (!normalizedType.contains("payment")
                && (normalizedType.contains("preapproval") || normalizedType.contains("subscription"))) {
            JsonNode preapproval = mercadoPagoRequest("GET", "/preapproval/" + dataId, null, sha256("webhook:" + eventId));
            List<BillingSubscription> linked = jdbc.query("""
                SELECT s.id, s.tenant_id, s.plan_id, s.status, p.price_amount, p.currency, p.billing_interval
                FROM saas_subscriptions s JOIN saas_plans p ON p.id=s.plan_id
                WHERE s.billing_provider='MERCADO_PAGO' AND s.provider_subscription_id=? LIMIT 1 FOR UPDATE OF s
                """, (rs, row) -> new BillingSubscription(rs.getObject("id", UUID.class),
                    rs.getObject("tenant_id", UUID.class), rs.getObject("plan_id", UUID.class), rs.getString("status"),
                    rs.getBigDecimal("price_amount"), rs.getString("currency").trim(), rs.getString("billing_interval")), dataId);
            BillingSubscription linkedSubscription = linked.stream().findFirst().orElse(null);
            int inserted = jdbc.update("""
                INSERT INTO saas_payment_events
                    (provider, provider_event_id, tenant_id, event_type, payload, signature_verified, status)
                VALUES ('MERCADO_PAGO', ?, ?, ?, CAST(? AS jsonb), TRUE, 'VERIFIED')
                ON CONFLICT (provider, provider_event_id) DO NOTHING
                """, eventId, linkedSubscription == null ? null : linkedSubscription.tenantId(),
                type.isBlank() ? "subscription_preapproval" : type, rawBody);
            if (inserted == 0) {
                List<String> states = jdbc.query("SELECT status FROM saas_payment_events WHERE provider='MERCADO_PAGO' AND provider_event_id=?",
                    (rs, row) -> rs.getString(1), eventId);
                if (!states.isEmpty() && "PROCESSED".equals(states.get(0))) return Map.of("received", "true");
            }
            if (linkedSubscription == null) {
                jdbc.update("UPDATE saas_payment_events SET status='FAILED', failure_code='SUBSCRIPTION_NOT_FOUND' WHERE provider='MERCADO_PAGO' AND provider_event_id=?", eventId);
                return Map.of("received", "true");
            }
            String providerReference = preapproval.path("external_reference").asText("");
            if (!providerReference.isBlank() && !providerReference.equals(linkedSubscription.id().toString())) {
                jdbc.update("UPDATE saas_payment_events SET status='FAILED', failure_code='EXTERNAL_REFERENCE_MISMATCH' WHERE provider='MERCADO_PAGO' AND provider_event_id=?", eventId);
                return Map.of("received", "true");
            }
            String providerStatus = preapproval.path("status").asText("").toLowerCase(Locale.ROOT);
            if ("cancelled".equals(providerStatus)) {
                jdbc.update("UPDATE saas_subscriptions SET status='CANCELLED', cancelled_at=now(), updated_at=now() WHERE id=? AND status <> 'CANCELLED'",
                    linkedSubscription.id());
            } else if ("paused".equals(providerStatus)) {
                jdbc.update("UPDATE saas_subscriptions SET status='SUSPENDED', cancelled_at=NULL, updated_at=now() WHERE id=? AND status IN ('PENDING','ACTIVE','PAST_DUE','SUSPENDED')",
                    linkedSubscription.id());
            }
            jdbc.update("UPDATE saas_payment_events SET status='PROCESSED', processed_at=now() WHERE provider='MERCADO_PAGO' AND provider_event_id=?", eventId);
            return Map.of("received", "true");
        }
        if (!normalizedType.contains("payment")) {
            jdbc.update("""
                INSERT INTO saas_payment_events
                    (provider, provider_event_id, event_type, payload, signature_verified, status, processed_at)
                VALUES ('MERCADO_PAGO', ?, ?, CAST(? AS jsonb), TRUE, 'PROCESSED', now())
                ON CONFLICT (provider, provider_event_id) DO NOTHING
                """, eventId, type.isBlank() ? "unknown" : type, rawBody);
            return Map.of("received", "true");
        }

        JsonNode payment = mercadoPagoRequest("GET", "/v1/payments/" + dataId, null, sha256("webhook:" + eventId));
        String paymentStatus = payment.path("status").asText("");
        String preapprovalId = payment.path("preapproval_id").asText("");
        String externalReference = payment.path("external_reference").asText("");
        List<BillingSubscription> matches = jdbc.query("""
            SELECT s.id, s.tenant_id, s.plan_id, s.status, p.price_amount, p.currency, p.billing_interval
            FROM saas_subscriptions s JOIN saas_plans p ON p.id=s.plan_id
            WHERE s.billing_provider='MERCADO_PAGO'
              AND ((? <> '' AND s.provider_subscription_id=?) OR (? = '' AND ? <> '' AND s.id::text=?))
            LIMIT 1 FOR UPDATE OF s
            """, (rs, row) -> new BillingSubscription(rs.getObject("id", UUID.class),
                rs.getObject("tenant_id", UUID.class), rs.getObject("plan_id", UUID.class), rs.getString("status"),
                rs.getBigDecimal("price_amount"), rs.getString("currency").trim(), rs.getString("billing_interval")),
            preapprovalId, preapprovalId, preapprovalId, externalReference, externalReference);
        BillingSubscription subscription = matches.stream().findFirst().orElse(null);
        UUID eventTenantId = subscription == null ? null : subscription.tenantId();
        int inserted = jdbc.update("""
            INSERT INTO saas_payment_events
                (provider, provider_event_id, tenant_id, event_type, payload, signature_verified, status)
            VALUES ('MERCADO_PAGO', ?, ?, ?, CAST(? AS jsonb), TRUE, 'VERIFIED')
            ON CONFLICT (provider, provider_event_id) DO NOTHING
            """, eventId, eventTenantId, type.isBlank() ? "payment" : type, rawBody);
        if (inserted == 0) {
            List<String> states = jdbc.query("SELECT status FROM saas_payment_events WHERE provider='MERCADO_PAGO' AND provider_event_id=?",
                (rs, row) -> rs.getString(1), eventId);
            if (!states.isEmpty() && "PROCESSED".equals(states.get(0))) return Map.of("received", "true");
        }
        if (subscription == null) {
            jdbc.update("UPDATE saas_payment_events SET status='FAILED', failure_code='SUBSCRIPTION_NOT_FOUND' WHERE provider='MERCADO_PAGO' AND provider_event_id=?",
                eventId);
            return Map.of("received", "true");
        }
        if (!externalReference.isBlank() && !externalReference.equals(subscription.id().toString())) {
            jdbc.update("UPDATE saas_payment_events SET status='FAILED', failure_code='EXTERNAL_REFERENCE_MISMATCH' WHERE provider='MERCADO_PAGO' AND provider_event_id=?",
                eventId);
            return Map.of("received", "true");
        }
        if (!"approved".equalsIgnoreCase(paymentStatus)) {
            jdbc.update("UPDATE saas_payment_events SET status='PROCESSED', processed_at=now() WHERE provider='MERCADO_PAGO' AND provider_event_id=?",
                eventId);
            return Map.of("received", "true");
        }

        BigDecimal paidAmount = payment.path("transaction_amount").decimalValue();
        String paidCurrency = payment.path("currency_id").asText("");
        if (paidAmount.compareTo(subscription.priceAmount()) != 0 || !paidCurrency.equalsIgnoreCase(subscription.currency())) {
            jdbc.update("UPDATE saas_payment_events SET status='FAILED', failure_code='AMOUNT_OR_CURRENCY_MISMATCH' WHERE provider='MERCADO_PAGO' AND provider_event_id=?",
                eventId);
            return Map.of("received", "true");
        }
        if (!Set.of("PENDING", "PAST_DUE", "ACTIVE").contains(subscription.status())) {
            jdbc.update("UPDATE saas_payment_events SET status='FAILED', failure_code='SUBSCRIPTION_NOT_ELIGIBLE' WHERE provider='MERCADO_PAGO' AND provider_event_id=?",
                eventId);
            return Map.of("received", "true");
        }
        String paymentId = payment.path("id").asText(dataId);
        int alreadyInvoiced = jdbc.queryForObject("SELECT count(*) FROM saas_invoices WHERE billing_provider='MERCADO_PAGO' AND provider_invoice_id=?", Integer.class, paymentId);
        if (alreadyInvoiced > 0) {
            jdbc.update("UPDATE saas_payment_events SET status='PROCESSED', processed_at=now() WHERE provider='MERCADO_PAGO' AND provider_event_id=?", eventId);
            return Map.of("received", "true");
        }
        OffsetDateTime periodStart = OffsetDateTime.now(ZoneOffset.UTC);
        String approvedAt = payment.path("date_approved").asText("");
        if (!approvedAt.isBlank()) {
            try { periodStart = OffsetDateTime.parse(approvedAt).withOffsetSameInstant(ZoneOffset.UTC); }
            catch (RuntimeException ignored) { /* Fall back to receipt time if provider timestamp is malformed. */ }
        }
        OffsetDateTime periodEnd = "YEARLY".equals(subscription.billingInterval())
            ? periodStart.plusYears(1) : periodStart.plusMonths(1);
        jdbc.update("""
            UPDATE saas_subscriptions SET status='ACTIVE', current_period_start=?, current_period_end=?,
                cancelled_at=NULL, updated_at=now()
            WHERE id=? AND status IN ('PENDING', 'PAST_DUE', 'ACTIVE')
            """, periodStart, periodEnd, subscription.id());
        jdbc.update("""
            INSERT INTO saas_invoices
                (tenant_id, subscription_id, idempotency_key, billing_provider, provider_invoice_id,
                 amount, currency, status, period_start, period_end, paid_at)
            VALUES (?, ?, ?, 'MERCADO_PAGO', ?, ?, ?, 'PAID', ?, ?, now())
            ON CONFLICT DO NOTHING
            """, subscription.tenantId(), subscription.id(), "mercadopago-payment-" + paymentId,
            paymentId, paidAmount, paidCurrency, periodStart, periodEnd);
        jdbc.update("UPDATE saas_payment_events SET status='PROCESSED', processed_at=now() WHERE provider='MERCADO_PAGO' AND provider_event_id=?",
            eventId);
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, action, resource_type, resource_id, metadata)
            VALUES (?, 'SAAS_PAYMENT_CONFIRMED', 'SAAS_SUBSCRIPTION', ?, CAST(? AS jsonb))
            """, subscription.tenantId(), subscription.id(),
            "{\"provider\":\"MERCADO_PAGO\",\"paymentId\":\"" + paymentId.replace("\"", "") + "\"}");
        return Map.of("received", "true");
    }

    private JsonNode mercadoPagoRequest(String method, String path, Map<String, Object> body, String idempotencyKey) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("https://api.mercadopago.com" + path))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + mercadoPagoAccessToken)
                .header("Accept", "application/json");
            if ("POST".equals(method) || "PUT".equals(method)) {
                builder.header("Content-Type", "application/json")
                    .header("X-Idempotency-Key", idempotencyKey);
                String json = objectMapper.writeValueAsString(body);
                if ("POST".equals(method)) builder.POST(HttpRequest.BodyPublishers.ofString(json));
                else builder.PUT(HttpRequest.BodyPublishers.ofString(json));
            } else {
                builder.GET();
            }
            HttpResponse<String> response = billingHttp.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The payment provider could not complete the request (HTTP " + response.statusCode() + ")");
            }
            return objectMapper.readTree(response.body());
        } catch (ResponseStatusException known) {
            throw known;
        } catch (Exception failure) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "The payment provider is temporarily unreachable; no payment was confirmed");
        }
    }

    private boolean validMercadoPagoSignature(String header, String requestId, String dataId) {
        if (header == null || requestId == null || requestId.isBlank() || dataId == null || dataId.isBlank()) return false;
        Map<String, String> parts = new HashMap<>();
        for (String part : header.split(",")) {
            int separator = part.indexOf('=');
            if (separator > 0) parts.put(part.substring(0, separator).trim(), part.substring(separator + 1).trim());
        }
        String timestamp = parts.get("ts");
        String supplied = parts.get("v1");
        if (timestamp == null || supplied == null || !supplied.matches("(?i)[0-9a-f]{64}")) return false;
        try {
            long seconds = Long.parseLong(timestamp);
            long now = Instant.now().getEpochSecond();
            if (seconds < now - 300 || seconds > now + 300) return false;
            String manifest = "id:" + dataId.trim().toLowerCase(Locale.ROOT)
                + ";request-id:" + requestId.trim() + ";ts:" + timestamp + ";";
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(mercadoPagoWebhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(expected, HexFormat.of().parseHex(supplied));
        } catch (Exception invalid) { return false; }
    }

    private static String signatureTimestamp(String header) {
        if (header != null) for (String part : header.split(",")) {
            if (part.trim().startsWith("ts=")) return part.trim().substring(3);
        }
        return "unknown";
    }

    private String trustedCheckoutUrl(String value) {
        try {
            URI uri = URI.create(value);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            boolean providerHost = host.equals("mercadopago.com") || host.endsWith(".mercadopago.com")
                || host.equals("mercadopago.com.br") || host.endsWith(".mercadopago.com.br");
            if (!"https".equalsIgnoreCase(uri.getScheme()) || !providerHost
                    || uri.getRawUserInfo() != null || uri.getRawFragment() != null) {
                throw new IllegalArgumentException("Untrusted checkout URL");
            }
            return uri.toString();
        } catch (RuntimeException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The payment provider returned an untrusted checkout URL");
        }
    }

    private void validateBillingReturnUrl() {
        try {
            URI uri = URI.create(billingReturnUrl.trim());
            boolean localHttp = "http".equalsIgnoreCase(uri.getScheme())
                && ("localhost".equalsIgnoreCase(uri.getHost()) || "127.0.0.1".equals(uri.getHost()));
            if ((! "https".equalsIgnoreCase(uri.getScheme()) && !localHttp) || uri.getHost() == null
                    || uri.getRawUserInfo() != null || uri.getRawFragment() != null) {
                throw new IllegalArgumentException("Invalid billing return URL");
            }
        } catch (RuntimeException invalid) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Billing return URL must be a valid HTTPS URL (HTTP localhost is allowed for development)");
        }
    }

    private static String subscriptionSql() { return """
            SELECT s.id,s.tenant_id,s.plan_id,p.code AS plan_code,p.display_name AS plan_name,
        p.price_amount,p.currency,p.billing_interval,s.status,s.billing_provider,s.current_period_start,s.current_period_end,
        s.cancelled_at,s.created_at FROM saas_subscriptions s JOIN saas_plans p ON p.id=s.plan_id"""; }
    private static SubscriptionView mapSubscription(java.sql.ResultSet rs,int row) throws java.sql.SQLException {
        return new SubscriptionView(rs.getObject("id",UUID.class),rs.getObject("tenant_id",UUID.class),rs.getObject("plan_id",UUID.class),
            rs.getString("plan_code"),rs.getString("plan_name"),rs.getBigDecimal("price_amount"),rs.getString("currency").trim(),
            rs.getString("billing_interval"),rs.getString("status"),rs.getString("billing_provider"),
            rs.getObject("current_period_start",OffsetDateTime.class),rs.getObject("current_period_end",OffsetDateTime.class),
            rs.getObject("cancelled_at",OffsetDateTime.class),rs.getObject("created_at",OffsetDateTime.class));
    }
    private static String sha256(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException("SHA-256 unavailable", impossible); }
    }
    public record PlanView(UUID id,String code,int version,String displayName,String description,BigDecimal priceAmount,
        String currency,String billingInterval,String entitlements) {}
    public record SubscriptionView(UUID id,UUID tenantId,UUID planId,String planCode,String planName,BigDecimal priceAmount,
        String currency,String billingInterval,String status,String billingProvider,OffsetDateTime currentPeriodStart,
        OffsetDateTime currentPeriodEnd,OffsetDateTime cancelledAt,OffsetDateTime createdAt) {}
    public record SubscribeRequest(@NotBlank @Pattern(regexp="^[A-Za-z0-9_-]{1,60}$") String planCode,
        @NotBlank @Size(max=120) String idempotencyKey) {}
    public record CheckoutRequest(@NotBlank @Pattern(regexp="^[A-Za-z0-9_-]{1,60}$") String planCode,
        @NotBlank @Size(max=120) String idempotencyKey) {}
    public record CheckoutView(UUID subscriptionId, String planCode, String checkoutUrl, String status) {}
    private record ExistingCheckout(UUID id, UUID planId, String status, String billingProvider,
        String providerSubscriptionId, String requestHash) {}
    private record BillingSubscription(UUID id, UUID tenantId, UUID planId, String status,
        BigDecimal priceAmount, String currency, String billingInterval) {}
}
