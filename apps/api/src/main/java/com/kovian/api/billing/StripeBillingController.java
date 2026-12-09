package com.kovian.api.billing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import com.kovian.api.tenant.TenantScoped;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.Duration;
import java.net.http.HttpClient;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

/** Tenant-scoped Stripe Billing endpoints. The webhook, not the browser, is authoritative for subscription state. */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/billing")
public class StripeBillingController {
    private final TenantAccessService tenantAccess;
    private final JdbcTemplate jdbc;
    private final RestClient stripe;
    private final ObjectMapper mapper;
    private final String secretKey;
    private final boolean allowLiveCheckout;
    private final String webhookSecret;
    private final String successUrl;
    private final String cancelUrl;
    private final String portalReturnUrl;
    private final BillingUrlPolicy urlPolicy;

    public StripeBillingController(TenantAccessService tenantAccess, JdbcTemplate jdbc, ObjectMapper mapper,
        @Value("${kovian.billing.stripe.secret-key:}") String secretKey,
        @Value("${kovian.billing.stripe.allow-live-checkout:false}") boolean allowLiveCheckout,
        @Value("${kovian.billing.stripe.webhook-secret:}") String webhookSecret,
        @Value("${kovian.billing.stripe.success-url}") String successUrl,
        @Value("${kovian.billing.stripe.cancel-url}") String cancelUrl,
        @Value("${kovian.billing.stripe.portal-return-url}") String portalReturnUrl,
        @Value("${kovian.billing.stripe.api-base-url:https://api.stripe.com}") String apiBaseUrl,
        @Value("${kovian.billing.stripe.allowed-return-origins:https://kovian.app}") String allowedReturnOrigins) {
        this.tenantAccess = tenantAccess;
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.secretKey = secretKey;
        this.allowLiveCheckout = allowLiveCheckout;
        this.webhookSecret = webhookSecret;
        this.urlPolicy = new BillingUrlPolicy(allowedReturnOrigins);
        this.successUrl = urlPolicy.validateReturnUrl(successUrl);
        this.cancelUrl = urlPolicy.validateReturnUrl(cancelUrl);
        this.portalReturnUrl = urlPolicy.validateReturnUrl(portalReturnUrl);
        var httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        this.stripe = RestClient.builder()
            .baseUrl(BillingUrlPolicy.validateStripeApiBaseUrl(apiBaseUrl).toString())
            .requestFactory(requestFactory)
            .defaultHeader("User-Agent", "KOVIAN-SaaS/1.0")
            .build();
    }

    @PostMapping({"/checkout", "/checkout-session"})
    @com.kovian.api.tenant.TenantScoped
    public CheckoutResponse checkout(@PathVariable String tenantSlug, @Valid @RequestBody CheckoutRequest input) {
        requireStripe();
        TenantMembership membership = membership(tenantSlug);
        requireBillingRole(membership);
        String plan = input.plan().toUpperCase(Locale.ROOT);
        String currency = input.currency().toUpperCase(Locale.ROOT);
        String interval = input.interval();
        if (!List.of("STARTER", "PRO", "BUSINESS").contains(plan) || !List.of("BRL", "EUR", "USD", "CAD").contains(currency))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported plan or currency.");
        String lookupPlan = plan.equals("PRO") ? "professional" : plan.toLowerCase(Locale.ROOT);
        String lookupKey = "kovian_" + lookupPlan + "_" + currency.toLowerCase(Locale.ROOT) + "_" + interval;
        JsonNode price = getPrice(lookupKey);
        if (!currency.equalsIgnoreCase(price.path("currency").asText())
            || !interval.equals(price.path("recurring").path("interval").asText())
            || price.path("unit_amount").asLong(-1) <= 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The configured regional price does not match the requested currency and interval.");
        String priceId = text(price, "id");
        String existingStatus = jdbc.query("SELECT subscription_status FROM tenant_billing_accounts WHERE tenant_id = ?", rs -> rs.next() ? rs.getString(1) : null, membership.tenantId());
        if (existingStatus != null && List.of("active", "trialing", "past_due", "unpaid").contains(existingStatus)) throw new ResponseStatusException(HttpStatus.CONFLICT, "This workspace already has a subscription. Use the billing portal to manage it.");
        String customer = jdbc.query("SELECT stripe_customer_id FROM tenant_billing_accounts WHERE tenant_id = ?",
            rs -> rs.next() ? rs.getString(1) : null, membership.tenantId());
        var form = new java.util.LinkedHashMap<String, String>();
        form.put("mode", "subscription");
        form.put("line_items[0][price]", priceId);
        form.put("line_items[0][quantity]", "1");
        form.put("success_url", successUrl + (successUrl.contains("?") ? "&" : "?") + "session_id={CHECKOUT_SESSION_ID}");
        form.put("cancel_url", cancelUrl);
        form.put("client_reference_id", membership.tenantId().toString());
        form.put("metadata[tenant_id]", membership.tenantId().toString());
        form.put("metadata[plan_code]", plan);
        form.put("metadata[currency]", currency);
        form.put("metadata[billing_interval]", interval);
        form.put("subscription_data[metadata][tenant_id]", membership.tenantId().toString());
        form.put("subscription_data[metadata][plan_code]", plan);
        if (StringUtils.hasText(customer)) form.put("customer", customer);
        else if (StringUtils.hasText(input.email())) form.put("customer_email", input.email().trim());
        String scopedIdempotencyKey = membership.tenantId() + ":" + input.idempotencyKey().trim();
        JsonNode session = postForm("/v1/checkout/sessions", form, scopedIdempotencyKey);
        String url = safeHostedStripeUrl(text(session, "url"));
        jdbc.update("INSERT INTO tenant_billing_accounts (tenant_id,stripe_price_id,plan_code,currency,billing_interval,subscription_status,updated_at) VALUES (?,?,?,?,?,'incomplete',now()) ON CONFLICT (tenant_id) DO UPDATE SET stripe_price_id=EXCLUDED.stripe_price_id,plan_code=EXCLUDED.plan_code,currency=EXCLUDED.currency,billing_interval=EXCLUDED.billing_interval,updated_at=now()",
            membership.tenantId(), priceId, plan, currency, interval);
        return new CheckoutResponse(url);
    }

    @GetMapping
    @com.kovian.api.tenant.TenantScoped
    public BillingStatus status(@PathVariable String tenantSlug) {
        TenantMembership membership = membership(tenantSlug);
        return jdbc.query("SELECT plan_code,currency,billing_interval,subscription_status,last_invoice_status,current_period_end,cancel_at_period_end FROM tenant_billing_accounts WHERE tenant_id = ?", rs -> rs.next()
            ? new BillingStatus(rs.getString("plan_code"), rs.getString("currency"), rs.getString("billing_interval"), rs.getString("subscription_status"), rs.getString("last_invoice_status"), rs.getTimestamp("current_period_end") == null ? null : rs.getTimestamp("current_period_end").toInstant().toString(), rs.getBoolean("cancel_at_period_end"))
            : new BillingStatus(null, null, null, "not_subscribed", null, null, false), membership.tenantId());
    }

    @PostMapping("/portal")
    @com.kovian.api.tenant.TenantScoped
    public PortalResponse portal(@PathVariable String tenantSlug) {
        requireStripe();
        TenantMembership membership = membership(tenantSlug);
        requireBillingRole(membership);
        String customer = jdbc.query("SELECT stripe_customer_id FROM tenant_billing_accounts WHERE tenant_id = ?",
            rs -> rs.next() ? rs.getString(1) : null, membership.tenantId());
        if (!StringUtils.hasText(customer)) throw new ResponseStatusException(HttpStatus.CONFLICT, "No Stripe customer exists for this workspace yet.");
        return new PortalResponse(safeHostedStripeUrl(text(postForm("/v1/billing_portal/sessions", Map.of("customer", customer, "return_url", portalReturnUrl)), "url")));
    }

    private static String safeHostedStripeUrl(String value) {
        try {
            return BillingUrlPolicy.validateStripeHostedUrl(value);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Billing provider returned an untrusted redirect URL.");
        }
    }

    @PostMapping("/webhook")
    @Transactional
    public Map<String, String> webhook(HttpServletRequest request, @RequestHeader(name = "Stripe-Signature", required = false) String signature) throws IOException {
        if (!StringUtils.hasText(webhookSecret)) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Billing webhook is not configured.");
        byte[] payload = request.getInputStream().readNBytes(1_000_001);
        if (payload.length > 1_000_000) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Webhook payload is too large.");
        if (!verifySignature(payload, signature, webhookSecret)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid webhook signature.");
        JsonNode event;
        try { event = mapper.readTree(payload); } catch (IOException e) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid webhook JSON."); }
        String id = text(event, "id");
        String type = text(event, "type");
        if (!StringUtils.hasText(id) || !id.matches("evt_[A-Za-z0-9]+")
            || !StringUtils.hasText(type) || !type.matches("[a-z][a-z0-9_.]{0,119}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Stripe event identity.");
        }
        long eventCreated = event.path("created").asLong(0);
        boolean orderedStatusEvent = type.startsWith("customer.subscription.")
            || type.equals("invoice.payment_failed") || type.equals("invoice.paid");
        if (orderedStatusEvent && eventCreated <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Billing state event has no valid creation timestamp.");
        }
        int claimed = jdbc.update("INSERT INTO stripe_webhook_events(event_id,event_type) VALUES (?,?) ON CONFLICT (event_id) DO NOTHING", id, type);
        if (claimed == 0) return Map.of("status", "already_processed");
        JsonNode object = event.path("data").path("object");
        if (type.equals("checkout.session.completed") || type.equals("checkout.session.async_payment_succeeded")) {
            String tenantText = object.path("metadata").path("tenant_id").asText(object.path("client_reference_id").asText(""));
            try {
                UUID tenantId = UUID.fromString(tenantText);
                jdbc.update("UPDATE tenant_billing_accounts SET stripe_customer_id=COALESCE(?,stripe_customer_id),stripe_subscription_id=COALESCE(?,stripe_subscription_id),updated_at=now() WHERE tenant_id=?",
                    expandableId(object.path("customer")), expandableId(object.path("subscription")), tenantId);
            } catch (IllegalArgumentException ignored) { /* Ignore events not created for a known KOVIAN tenant. */ }
        } else if (type.startsWith("customer.subscription.")) {
            String subscriptionId = text(object, "id");
            String status = object.path("status").asText("incomplete");
            long periodEnd = object.path("current_period_end").asLong(0);
            String customerId = expandableId(object.path("customer"));
            String priceId = object.path("items").path("data").path(0).path("price").path("id").asText(null);
            // Subscription events can arrive before checkout.session.completed. Use the
            // tenant metadata written at subscription creation, then fall back to known
            // provider IDs for older subscriptions that lack metadata.
            String tenantText = object.path("metadata").path("tenant_id").asText("");
            int updated = 0;
            try {
                UUID tenantId = UUID.fromString(tenantText);
                updated = jdbc.update("UPDATE tenant_billing_accounts SET stripe_customer_id=COALESCE(?,stripe_customer_id),stripe_subscription_id=?,subscription_status=?,current_period_end=CASE WHEN ? > 0 THEN to_timestamp(?) ELSE current_period_end END,cancel_at_period_end=?,stripe_price_id=COALESCE(?,stripe_price_id),stripe_subscription_event_created_at=?,updated_at=now() WHERE tenant_id=? AND stripe_subscription_event_created_at < ?",
                    customerId, subscriptionId, status, periodEnd, periodEnd, object.path("cancel_at_period_end").asBoolean(false), priceId, eventCreated, tenantId, eventCreated);
            } catch (IllegalArgumentException ignored) {
                // Older subscription objects may not have tenant metadata.
            }
            if (updated == 0) {
                // Prefer the immutable subscription ID. A broad OR can update two
                // tenant rows if a stale/mismatched customer ID accompanies a known subscription.
                int matchedSubscription = jdbc.update("UPDATE tenant_billing_accounts SET stripe_customer_id=COALESCE(?,stripe_customer_id),stripe_subscription_id=?,subscription_status=?,current_period_end=CASE WHEN ? > 0 THEN to_timestamp(?) ELSE current_period_end END,cancel_at_period_end=?,stripe_price_id=COALESCE(?,stripe_price_id),stripe_subscription_event_created_at=?,updated_at=now() WHERE stripe_subscription_id=? AND stripe_subscription_event_created_at < ?",
                    customerId, subscriptionId, status, periodEnd, periodEnd, object.path("cancel_at_period_end").asBoolean(false), priceId, eventCreated, subscriptionId, eventCreated);
                if (matchedSubscription == 0 && customerId != null) {
                    jdbc.update("UPDATE tenant_billing_accounts SET stripe_customer_id=COALESCE(?,stripe_customer_id),stripe_subscription_id=?,subscription_status=?,current_period_end=CASE WHEN ? > 0 THEN to_timestamp(?) ELSE current_period_end END,cancel_at_period_end=?,stripe_price_id=COALESCE(?,stripe_price_id),stripe_subscription_event_created_at=?,updated_at=now() WHERE stripe_customer_id=? AND stripe_subscription_id IS NULL AND stripe_subscription_event_created_at < ?",
                        customerId, subscriptionId, status, periodEnd, periodEnd, object.path("cancel_at_period_end").asBoolean(false), priceId, eventCreated, customerId, eventCreated);
                }
            }
        } else if (type.equals("invoice.payment_failed") || type.equals("invoice.paid")) {
            String subscriptionId = expandableId(object.path("subscription"));
            if (subscriptionId != null) jdbc.update("UPDATE tenant_billing_accounts SET last_invoice_status=?,stripe_invoice_event_created_at=?,updated_at=now() WHERE stripe_subscription_id=? AND stripe_invoice_event_created_at < ?",
                type.equals("invoice.paid") ? "paid" : "payment_failed", eventCreated, subscriptionId, eventCreated);
        }
        return Map.of("status", "processed");
    }

    private JsonNode getPrice(String key) {
        try {
            JsonNode response = stripe.get().uri(uri -> uri.path("/v1/prices").queryParam("lookup_keys[]", key).queryParam("active", true).build())
                .headers(h -> h.setBasicAuth(secretKey, "")).retrieve().body(JsonNode.class);
            JsonNode data = response == null ? null : response.path("data");
            if (data == null || !data.isArray() || data.size() != 1 || !key.equals(data.get(0).path("lookup_key").asText())
                || !data.get(0).path("active").asBoolean(false) || !"recurring".equals(data.get(0).path("type").asText()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "The configured regional price is missing or ambiguous.");
            return data.get(0);
        } catch (RestClientResponseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Billing provider could not resolve the price.");
        }
    }

    private JsonNode postForm(String path, Map<String, String> fields) {
        return postForm(path, fields, null);
    }

    private JsonNode postForm(String path, Map<String, String> fields, String idempotencyKey) {
        String body = fields.entrySet().stream().map(e -> java.net.URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "=" + java.net.URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8)).collect(java.util.stream.Collectors.joining("&"));
        try {
            JsonNode response = stripe.post().uri(path).headers(h -> { h.setBasicAuth(secretKey, ""); h.setContentType(org.springframework.http.MediaType.APPLICATION_FORM_URLENCODED); if (StringUtils.hasText(idempotencyKey)) h.set("Idempotency-Key", idempotencyKey); }).body(body).retrieve().body(JsonNode.class);
            if (response == null) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Empty response from billing provider.");
            return response;
        } catch (RestClientResponseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Billing provider could not complete the request.");
        }
    }

    private TenantMembership membership(String slug) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken jwt)) throw new AccessDeniedException("Validated bearer identity is required.");
        return tenantAccess.resolveActiveMembership(jwt, slug);
    }
    private static void requireBillingRole(TenantMembership m) { if (!List.of("OWNER","ADMIN").contains(m.role())) throw new AccessDeniedException("Only workspace owners or admins can manage billing."); }
    private void requireStripe() { if (!StringUtils.hasText(secretKey) || !secretKey.startsWith("sk_")) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Billing is not configured."); if (secretKey.startsWith("sk_live_") && !allowLiveCheckout) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Live billing is disabled until production release approval."); }
    private static String text(JsonNode node, String field) { String value = node == null ? null : node.path(field).asText(null); if (!StringUtils.hasText(value)) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Billing provider response was incomplete."); return value; }
    private static String expandableId(JsonNode node) { if (node == null || node.isNull()) return null; return node.isTextual() ? node.asText() : node.path("id").asText(null); }
    private static boolean verifySignature(byte[] payload, String header, String secret) {
        if (!StringUtils.hasText(header)) return false;
        String timestamp = null; List<String> signatures = new ArrayList<>();
        for (String part : header.split(",")) { String[] pair = part.split("=", 2); if (pair.length != 2) continue; if (pair[0].equals("t")) timestamp = pair[1]; if (pair[0].equals("v1")) signatures.add(pair[1]); }
        if (timestamp == null || signatures.isEmpty()) return false;
        long epoch; try { epoch = Long.parseLong(timestamp); } catch (NumberFormatException e) { return false; }
        if (Math.abs(Instant.now().getEpochSecond() - epoch) > 300) return false;
        try {
            Mac mac = Mac.getInstance("HmacSHA256"); mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] prefix = (timestamp + ".").getBytes(StandardCharsets.UTF_8); byte[] message = new byte[prefix.length + payload.length];
            System.arraycopy(prefix,0,message,0,prefix.length); System.arraycopy(payload,0,message,prefix.length,payload.length);
            String expected = java.util.HexFormat.of().formatHex(mac.doFinal(message));
            for (String signature : signatures) if (MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII), signature.getBytes(StandardCharsets.US_ASCII))) return true;
            return false;
        } catch (Exception e) { return false; }
    }

    public record CheckoutRequest(@NotBlank @Pattern(regexp="(?i)STARTER|PRO|BUSINESS") String plan,
        @NotBlank @Pattern(regexp="(?i)BRL|EUR|USD|CAD") String currency,
        @NotBlank @Pattern(regexp="month|year") String interval, @Email String email,
        @NotBlank @jakarta.validation.constraints.Size(min=16, max=255) @Pattern(regexp="[A-Za-z0-9_-]+") String idempotencyKey) {}
    public record CheckoutResponse(String url) {}
    public record BillingStatus(String plan, String currency, String interval, String status, String invoiceStatus, String currentPeriodEnd, boolean cancelAtPeriodEnd) {}
    public record PortalResponse(String url) {}
}
