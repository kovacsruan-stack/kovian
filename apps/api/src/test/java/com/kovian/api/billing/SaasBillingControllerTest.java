package com.kovian.api.billing;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class SaasBillingControllerTest {
    @Mock JdbcTemplate jdbc;
    @Mock TenantAccessService tenantAccess;

    private SaasBillingController controller;
    private final UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000911");
    private final UUID membershipId = UUID.fromString("00000000-0000-0000-0000-000000000922");

    @BeforeEach
    void setUp() {
        controller = new SaasBillingController(jdbc, tenantAccess);
        ReflectionTestUtils.setField(controller, "objectMapper", new ObjectMapper());
    }

    @Test
    void staffCannotStartFreeSubscription() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(membership("STAFF"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.startSubscription(auth(false), "atelier-demo",
                new SaasBillingController.SubscribeRequest("FREE", "free-key")));

        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void staffCannotStartPaidCheckout() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(membership("STAFF"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.createPaidCheckout(auth(true), "atelier-demo",
                new SaasBillingController.CheckoutRequest("PRO", "paid-key")));

        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void checkoutFailsClosedWhenProviderConfigurationIsMissing() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(membership("OWNER"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.createPaidCheckout(auth(true), "atelier-demo",
                new SaasBillingController.CheckoutRequest("PRO", "paid-key")));

        assertEquals(503, error.getStatusCode().value());
        assertTrue(error.getReason().contains("No charge was attempted"));
        verifyNoInteractions(jdbc);
    }

    @Test
    void webhookFailsClosedWhenProviderConfigurationIsMissing() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.mercadoPagoWebhook("attacker-chosen-slug", null, null, "123", "payment", "{}"));

        assertEquals(503, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void checkoutUrlTrustBoundaryAcceptsOnlyHttpsMercadoPagoHosts() throws Exception {
        assertEquals("https://www.mercadopago.com.br/checkout/v1/redirect",
            invokeTrustedCheckoutUrl("https://www.mercadopago.com.br/checkout/v1/redirect"));

        assertThrows(ResponseStatusException.class,
            () -> invokeTrustedCheckoutUrl("https://mercadopago.com.br.attacker.example/checkout"));
        assertThrows(ResponseStatusException.class,
            () -> invokeTrustedCheckoutUrl("http://www.mercadopago.com.br/checkout"));
        assertThrows(ResponseStatusException.class,
            () -> invokeTrustedCheckoutUrl("https://user@www.mercadopago.com.br/checkout"));
    }

    @Test
    void checkoutRejectsUnverifiedEmailBeforeDatabaseAccess() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(membership("OWNER"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.createPaidCheckout(auth(false), "atelier-demo",
                new SaasBillingController.CheckoutRequest("PRO", "paid-key")));

        assertEquals(400, error.getStatusCode().value());
        assertTrue(error.getReason().contains("verified account email"));
        verifyNoInteractions(jdbc);
    }

    @Test
    void webhookRejectsInvalidSignatureBeforeDatabaseAccessWhenConfigured() {
        ReflectionTestUtils.setField(controller, "mercadoPagoAccessToken", "test-access-token");
        ReflectionTestUtils.setField(controller, "mercadoPagoWebhookSecret", "test-webhook-secret");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.mercadoPagoWebhook("arbitrary-slug", "ts=1,v1=00", "request-1", "123", "payment",
                "{\"type\":\"payment\",\"data\":{\"id\":\"123\"}}"));

        assertEquals(401, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void webhookSignatureMustBeFreshAndBoundToRequestIdAndDataId() throws Exception {
        String secret = "test-webhook-secret";
        ReflectionTestUtils.setField(controller, "mercadoPagoWebhookSecret", secret);
        long timestamp = Instant.now().getEpochSecond();
        String header = "ts=" + timestamp + ",v1=" + sign("AbC-123", "request-1", timestamp, secret);

        assertTrue(invokeValidSignature(header, "request-1", "AbC-123"));
        assertFalse(invokeValidSignature(header, "request-2", "AbC-123"),
            "a valid digest must not be reusable with another request id");
        assertFalse(invokeValidSignature(header, "request-1", "different-id"),
            "a valid digest must not be reusable for another provider object");
    }

    @Test
    void webhookSignatureRejectsStaleFutureAndMalformedTimestamps() throws Exception {
        String secret = "test-webhook-secret";
        ReflectionTestUtils.setField(controller, "mercadoPagoWebhookSecret", secret);
        long now = Instant.now().getEpochSecond();

        String stale = "ts=" + (now - 310) + ",v1=" + sign("123", "request-1", now - 301, secret);
        String future = "ts=" + (now + 310) + ",v1=" + sign("123", "request-1", now + 301, secret);
        assertFalse(invokeValidSignature(stale, "request-1", "123"));
        assertFalse(invokeValidSignature(future, "request-1", "123"));
        assertFalse(invokeValidSignature("ts=not-a-time,v1=" + "a".repeat(64), "request-1", "123"));
        assertFalse(invokeValidSignature("ts=" + now + ",v1=xyz", "request-1", "123"));
        assertFalse(invokeValidSignature("ts=" + now + ",v1=" + "a".repeat(64), "", "123"));
    }

    @Test
    void billingReturnUrlAllowsHttpsAndLocalDevelopmentButRejectsUnsafeUrls() throws Exception {
        ReflectionTestUtils.setField(controller, "billingReturnUrl", "https://billing.example.test/return");
        invokeValidateBillingReturnUrl();

        ReflectionTestUtils.setField(controller, "billingReturnUrl", "http://localhost:5173/billing");
        invokeValidateBillingReturnUrl();

        for (String unsafe : new String[] {
                "http://billing.example.test/return",
                "https://user@billing.example.test/return",
                "https://billing.example.test/return#fragment",
                "https:///missing-host"
        }) {
            ReflectionTestUtils.setField(controller, "billingReturnUrl", unsafe);
            ResponseStatusException error = assertThrows(ResponseStatusException.class, this::invokeValidateBillingReturnUrl);
            assertEquals(503, error.getStatusCode().value(), unsafe);
        }
    }

    private boolean invokeValidSignature(String header, String requestId, String dataId) throws Exception {
        Method method = SaasBillingController.class.getDeclaredMethod(
            "validMercadoPagoSignature", String.class, String.class, String.class);
        method.setAccessible(true);
        return (boolean) method.invoke(controller, header, requestId, dataId);
    }

    private void invokeValidateBillingReturnUrl() throws Exception {
        Method method = SaasBillingController.class.getDeclaredMethod("validateBillingReturnUrl");
        method.setAccessible(true);
        try {
            method.invoke(controller);
        } catch (InvocationTargetException wrapped) {
            if (wrapped.getCause() instanceof ResponseStatusException responseStatus) throw responseStatus;
            throw wrapped;
        }
    }

    private static String sign(String dataId, String requestId, long timestamp, String secret) throws Exception {
        String manifest = "id:" + dataId.trim().toLowerCase(java.util.Locale.ROOT)
            + ";request-id:" + requestId.trim() + ";ts:" + timestamp + ";";
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8)));
    }

    private TenantMembership membership(String role) {
        return new TenantMembership(tenantId, "atelier-demo", role, membershipId);
    }

    private JwtAuthenticationToken auth(boolean verifiedEmail) {
        Jwt token = Jwt.withTokenValue("unit-test-token")
            .header("alg", "none")
            .issuer("https://issuer.example")
            .subject("user-123")
            .claim("email", "owner@example.com")
            .claim("email_verified", verifiedEmail)
            .build();
        return new JwtAuthenticationToken(token);
    }

    private String invokeTrustedCheckoutUrl(String value) throws Exception {
        Method method = SaasBillingController.class.getDeclaredMethod("trustedCheckoutUrl", String.class);
        method.setAccessible(true);
        try {
            return (String) method.invoke(controller, value);
        } catch (InvocationTargetException wrapped) {
            if (wrapped.getCause() instanceof ResponseStatusException responseStatus) throw responseStatus;
            throw wrapped;
        }
    }
}
