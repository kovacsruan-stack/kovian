package com.kovian.api.customer;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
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

class CustomerPortalControllerTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final TenantAccessService tenantAccess = mock(TenantAccessService.class);
    private final CustomerPortalRateLimiter rateLimiter = mock(CustomerPortalRateLimiter.class);
    private final CustomerPortalController controller = new CustomerPortalController(jdbc, tenantAccess, rateLimiter);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void unauthenticatedInvitationFailsBeforeDatabaseAccess() {
        assertThrows(AccessDeniedException.class,
            () -> controller.invite("tenant", UUID.randomUUID()));
        verifyNoInteractions(jdbc, tenantAccess);
    }

    @Test
    void viewerCannotCreatePortalInvitation() {
        authenticate(true);
        when(tenantAccess.resolveActiveMembership(any(), eq("tenant")))
            .thenReturn(new TenantMembership(UUID.randomUUID(), "tenant", "VIEWER"));

        assertThrows(AccessDeniedException.class,
            () -> controller.invite("tenant", UUID.randomUUID()));
        verifyNoInteractions(jdbc);
    }

    @Test
    void invitationRedemptionRequiresIssuerVerifiedEmailBeforeDatabaseAccess() {
        authenticate(false);

        assertThrows(AccessDeniedException.class,
            () -> controller.redeem(new CustomerPortalController.RedeemInvitationRequest("a".repeat(43))));
        verifyNoInteractions(jdbc, tenantAccess);
    }

    private static void authenticate(boolean emailVerified) {
        Jwt jwt = Jwt.withTokenValue("test-token")
            .header("alg", "RS256")
            .issuer("https://identity.example")
            .subject("customer-subject")
            .claim("email", "customer@example.com")
            .claim("email_verified", emailVerified)
            .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }
}
