package com.kovian.api.billing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StripeBillingControllerTest {

    private static final String WEBHOOK_SECRET = "whsec_test_secret_not_logged";
    private static final String TEST_SECRET_KEY = "sk_test_51KovianSecretNotLogged";

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private StripeBillingController controller(TenantAccessService tenantAccess, JdbcTemplate jdbc, String secretKey, boolean allowLive) {
        return new StripeBillingController(
            tenantAccess,
            jdbc,
            new ObjectMapper(),
            secretKey,
            allowLive,
            WEBHOOK_SECRET,
            "https://kovian.app/billing/success",
            "https://kovian.app/billing/cancel",
            "https://kovian.app/billing",
            "https://api.stripe.com",
            "https://kovian.app"
        );
    }

    private void authenticateJwt() {
        Jwt jwt = Jwt.withTokenValue("tok")
            .header("alg", "RS256")
            .subject("sub-1")
            .issuer("https://auth.kovian.test/realms/kovian")
            .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @Test
    void checkoutRejectsUnauthenticatedAndNonAdminMemberships() {
        TenantAccessService access = mock(TenantAccessService.class);
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        StripeBillingController billing = controller(access, jdbc, TEST_SECRET_KEY, false);
        var req = new StripeBillingController.CheckoutRequest("PRO", "EUR", "month", "owner@kovian.test", "idem_key_1234567890");

        assertThatThrownBy(() -> billing.checkout("acme", req))
            .isInstanceOf(AccessDeniedException.class);

        authenticateJwt();
        UUID tenantId = UUID.randomUUID();
        when(access.resolveActiveMembership(any(), eq("acme")))
            .thenReturn(new TenantMembership(tenantId, "acme", "MANAGER"));

        assertThatThrownBy(() -> billing.checkout("acme", req))
            .isInstanceOf(AccessDeniedException.class)
            .hasMessageContaining("Only workspace owners or admins can manage billing");
    }

    @Test
    void checkoutRejectsUnsupportedCurrencyOrPlanAndBlocksUnapprovedLiveKeyWithoutLeakingSecrets() {
        TenantAccessService access = mock(TenantAccessService.class);
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        authenticateJwt();
        UUID tenantId = UUID.randomUUID();
        when(access.resolveActiveMembership(any(), eq("acme")))
            .thenReturn(new TenantMembership(tenantId, "acme", "OWNER"));

        StripeBillingController liveBlocked = controller(access, jdbc, "sk_live_SensitiveKeyValue123", false);
        var validReq = new StripeBillingController.CheckoutRequest("PRO", "USD", "year", "owner@kovian.test", "idem_key_1234567890");
        assertThatThrownBy(() -> liveBlocked.checkout("acme", validReq))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                ResponseStatusException rse = (ResponseStatusException) ex;
                assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                assertThat(rse.getReason()).doesNotContain("sk_live_SensitiveKeyValue123");
            });

        StripeBillingController billing = controller(access, jdbc, TEST_SECRET_KEY, false);
        var badCurrency = new StripeBillingController.CheckoutRequest("STARTER", "GBP", "month", null, "idem_key_1234567890");
        assertThatThrownBy(() -> billing.checkout("acme", badCurrency))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void webhookVerifiesSignatureRejectsReplaysDeduplicatesAndScopesTenantUpdates() throws Exception {
        TenantAccessService access = mock(TenantAccessService.class);
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        StripeBillingController billing = controller(access, jdbc, TEST_SECRET_KEY, false);

        UUID tenantA = UUID.randomUUID();
        long now = Instant.now().getEpochSecond();
        String payload = """
            {
              "id": "evt_1PxyzTestEvent01",
              "type": "customer.subscription.updated",
              "created": %d,
              "data": {
                "object": {
                  "id": "sub_123",
                  "customer": "cus_123",
                  "status": "active",
                  "current_period_end": %d,
                  "cancel_at_period_end": false,
                  "metadata": { "tenant_id": "%s" },
                  "items": { "data": [{ "price": { "id": "price_eur_pro" } }] }
                }
              }
            }
            """.formatted(now, now + 2_592_000, tenantA);

        MockHttpServletRequest badSigReq = new MockHttpServletRequest();
        badSigReq.setContent(payload.getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> billing.webhook(badSigReq, "t=" + now + ",v1=deadbeef"))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);

        long staleTimestamp = now - 600;
        String staleSig = sign(staleTimestamp, payload);
        MockHttpServletRequest replayReq = new MockHttpServletRequest();
        replayReq.setContent(payload.getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> billing.webhook(replayReq, staleSig))
            .isInstanceOf(ResponseStatusException.class)
            .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
            .isEqualTo(HttpStatus.BAD_REQUEST);

        String validSig = sign(now, payload);
        when(jdbc.update(contains("INSERT INTO stripe_webhook_events"), eq("evt_1PxyzTestEvent01"), eq("customer.subscription.updated")))
            .thenReturn(1);
        when(jdbc.update(contains("WHERE tenant_id=? AND stripe_subscription_event_created_at < ?"),
            eq("cus_123"), eq("sub_123"), eq("active"), any(), any(), eq(false), eq("price_eur_pro"), eq(now), eq(tenantA), eq(now)))
            .thenReturn(1);

        MockHttpServletRequest validReq = new MockHttpServletRequest();
        validReq.setContent(payload.getBytes(StandardCharsets.UTF_8));
        Map<String, String> firstResult = billing.webhook(validReq, validSig);
        assertThat(firstResult).containsEntry("status", "processed");
        verify(jdbc).update(contains("WHERE tenant_id=? AND stripe_subscription_event_created_at < ?"),
            eq("cus_123"), eq("sub_123"), eq("active"), any(), any(), eq(false), eq("price_eur_pro"), eq(now), eq(tenantA), eq(now));

        when(jdbc.update(contains("INSERT INTO stripe_webhook_events"), eq("evt_1PxyzTestEvent01"), eq("customer.subscription.updated")))
            .thenReturn(0);
        MockHttpServletRequest duplicateReq = new MockHttpServletRequest();
        duplicateReq.setContent(payload.getBytes(StandardCharsets.UTF_8));
        Map<String, String> duplicateResult = billing.webhook(duplicateReq, validSig);
        assertThat(duplicateResult).containsEntry("status", "already_processed");
    }

    @Test
    void hostedStripeUrlPolicyAcceptsOnlyStripeHttpsRedirects() {
        assertThat(BillingUrlPolicy.validateStripeHostedUrl("https://checkout.stripe.com/c/pay/cs_test_123"))
            .isEqualTo("https://checkout.stripe.com/c/pay/cs_test_123");
        assertThat(BillingUrlPolicy.validateStripeHostedUrl("https://billing.stripe.com/p/session/test_123"))
            .isEqualTo("https://billing.stripe.com/p/session/test_123");
        assertThatThrownBy(() -> BillingUrlPolicy.validateStripeHostedUrl("https://evil.example.com/checkout"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BillingUrlPolicy.validateStripeHostedUrl("http://checkout.stripe.com/c/pay/cs_test_123"))
            .isInstanceOf(IllegalArgumentException.class);
    }

    private static String sign(long timestamp, String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(WEBHOOK_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] digest = mac.doFinal((timestamp + "." + payload).getBytes(StandardCharsets.UTF_8));
        return "t=" + timestamp + ",v1=" + HexFormat.of().formatHex(digest);
    }
}
