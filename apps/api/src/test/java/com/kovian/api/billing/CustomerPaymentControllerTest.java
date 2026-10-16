package com.kovian.api.billing;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class CustomerPaymentControllerTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final TenantAccessService tenantAccess = mock(TenantAccessService.class);
    private final CustomerPaymentController controller = new CustomerPaymentController(jdbc, tenantAccess);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void unauthenticatedPaymentReadFailsBeforeDatabaseAccess() {
        assertThrows(AccessDeniedException.class, () -> controller.listCharges("tenant", null, null, 100, 0));
        verifyNoInteractions(jdbc, tenantAccess);
    }

    @Test
    void viewerCannotCreateManualCustomerCharge() {
        authenticate();
        when(tenantAccess.resolveActiveMembership(any(), eq("tenant")))
            .thenReturn(new TenantMembership(UUID.randomUUID(), "tenant", "VIEWER"));

        var request = new CustomerPaymentController.CreateChargeRequest(
            UUID.randomUUID(), 5_000, "Personal training session", null, "charge-idempotency-001");

        assertThrows(AccessDeniedException.class, () -> controller.createManualCharge("tenant", request));
        verifyNoInteractions(jdbc);
    }

    @Test
    void viewerCannotRecordManualPaymentAsReceived() {
        authenticate();
        when(tenantAccess.resolveActiveMembership(any(), eq("tenant")))
            .thenReturn(new TenantMembership(UUID.randomUUID(), "tenant", "VIEWER"));

        var request = new CustomerPaymentController.RecordManualPaymentRequest(
            "payment-idempotency-001", "bank transfer ref");

        assertThrows(AccessDeniedException.class,
            () -> controller.recordManualPayment("tenant", UUID.randomUUID(), request));
        verifyNoInteractions(jdbc);
    }

    private static void authenticate() {
        Jwt jwt = Jwt.withTokenValue("test-token")
            .header("alg", "RS256")
            .issuer("https://identity.example")
            .subject("staff-subject")
            .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }
}
