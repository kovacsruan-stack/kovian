package com.kovian.api.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

class MakeupCreditControllerTest {
    private final JdbcTemplate jdbc = org.mockito.Mockito.mock(JdbcTemplate.class);
    private final TenantAccessService tenantAccess = org.mockito.Mockito.mock(TenantAccessService.class);
    private final MakeupCreditController controller = new MakeupCreditController(jdbc, tenantAccess);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void unauthenticatedRequestFailsClosedBeforeTenantResolution() {
        SecurityContextHolder.clearContext();

        assertThrows(AccessDeniedException.class, () -> controller.list(
            "studio", UUID.randomUUID(), 100, 0));

        verifyNoInteractions(tenantAccess, jdbc);
    }

    @Test
    void viewerCannotGrantCredits() {
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        authenticate();
        when(tenantAccess.resolveActiveMembership(any(JwtAuthenticationToken.class), eq("studio")))
            .thenReturn(new TenantMembership(tenantId, "studio", "VIEWER"));

        assertThrows(AccessDeniedException.class, () -> controller.grant("studio", customerId,
            new MakeupCreditController.GrantRequest(2, "Reposição autorizada", "grant-key-0000001")));

        verify(tenantAccess).resolveActiveMembership(any(JwtAuthenticationToken.class), eq("studio"));
        verifyNoInteractions(jdbc);
    }

    @Test
    void viewerCannotRestoreCredits() {
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        authenticate();
        when(tenantAccess.resolveActiveMembership(any(JwtAuthenticationToken.class), eq("studio")))
            .thenReturn(new TenantMembership(tenantId, "studio", "VIEWER"));

        assertThrows(AccessDeniedException.class, () -> controller.restore("studio", customerId,
            new MakeupCreditController.RestoreRequest(UUID.randomUUID(), "Dentro do prazo", "restore-key-000001")));

        verify(tenantAccess).resolveActiveMembership(any(JwtAuthenticationToken.class), eq("studio"));
        verifyNoInteractions(jdbc);
    }

    @Test
    void ledgerPaginationIsBoundedBeforeDatabaseRead() {
        authenticate();
        when(tenantAccess.resolveActiveMembership(any(JwtAuthenticationToken.class), eq("studio")))
            .thenReturn(new TenantMembership(UUID.randomUUID(), "studio", "VIEWER"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.list("studio", UUID.randomUUID(), 201, 0));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(jdbc);
    }

    private static void authenticate() {
        Jwt jwt = Jwt.withTokenValue("test-token")
            .header("alg", "none")
            .issuer("https://issuer.example.test")
            .subject("integration-user")
            .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }
}
