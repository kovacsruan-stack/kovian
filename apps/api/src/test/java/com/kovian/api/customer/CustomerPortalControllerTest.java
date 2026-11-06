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
    private final CustomerAuthService customerAuth = mock(CustomerAuthService.class);
    private final CustomerPortalController controller =
        new CustomerPortalController(jdbc, tenantAccess, rateLimiter, customerAuth);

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

    @Test
    void passwordRecoveryIsRateLimitedByIpAndNormalizedEmail() {
        org.springframework.mock.web.MockHttpServletRequest request =
            new org.springframework.mock.web.MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.10");

        when(customerAuth.forgotPassword(" Cliente@Example.com "))
            .thenReturn(new CustomerAuthService.ForgotPasswordResponse(
                true, "Se o e-mail estiver cadastrado, as instruções serão processadas.", null
            ));
        var response = controller.forgotPassword(
            new CustomerPortalController.ForgotPasswordRequest(" Cliente@Example.com "),
            request
        );

        org.junit.jupiter.api.Assertions.assertTrue(response.success());
        org.junit.jupiter.api.Assertions.assertNull(response.recoveryToken());
        verify(rateLimiter).enforce(
            eq("portal-recovery-ip"), eq("203.0.113.10"), eq(20),
            eq(java.time.Duration.ofHours(1))
        );
        verify(rateLimiter).enforce(
            eq("portal-recovery-email"), eq("cliente@example.com"), eq(5),
            eq(java.time.Duration.ofHours(1))
        );
        verifyNoInteractions(jdbc);
    }

    @Test
    void invitationActivationIsThrottledByIpAndTokenBeforeActivation() {
        org.springframework.mock.web.MockHttpServletRequest request =
            new org.springframework.mock.web.MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.11");
        String token = "a".repeat(43);
        when(customerAuth.activateInvitation(token, "StrongPassword123!", null))
            .thenReturn(null);

        controller.activateInvitation(
            new CustomerPortalController.ActivateInvitationRequest(token, "StrongPassword123!", null),
            request
        );

        verify(rateLimiter).enforce(
            eq("portal-invitation-activate-ip"), eq("203.0.113.11"), eq(10),
            eq(java.time.Duration.ofMinutes(15))
        );
        verify(rateLimiter).enforce(
            eq("portal-invitation-activate-token"), eq(token), eq(5),
            eq(java.time.Duration.ofHours(1))
        );
    }

    @Test
    void passwordResetIsThrottledByBothIpAndToken() {
        org.springframework.mock.web.MockHttpServletRequest request =
            new org.springframework.mock.web.MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.12");
        String token = "b".repeat(43);

        controller.resetPassword(
            new CustomerPortalController.ResetPasswordRequest(token, "NewPassword123!"),
            request
        );

        verify(rateLimiter).enforce(
            eq("portal-reset-ip"), eq("203.0.113.12"), eq(10),
            eq(java.time.Duration.ofMinutes(15))
        );
        verify(rateLimiter).enforce(
            eq("portal-reset-token"), eq(token), eq(5),
            eq(java.time.Duration.ofHours(1))
        );
        verify(customerAuth).resetPassword(token, "NewPassword123!");
    }


    @Test
    void linkingAnInvitationRequiresAnAuthenticatedCustomerAndAppliesRateLimits() {
        UUID accountId = UUID.randomUUID();
        String sessionToken = "customer-session-token";
        String invitationToken = "c".repeat(43);
        var account = new CustomerAuthService.CustomerAccountView(
            accountId, "cliente@example.com", "Cliente", "ACTIVE", UUID.randomUUID()
        );
        when(customerAuth.authenticateSessionToken(sessionToken)).thenReturn(account);
        org.springframework.mock.web.MockHttpServletRequest request =
            new org.springframework.mock.web.MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.13");

        controller.linkInvitation(
            sessionToken,
            new CustomerPortalController.LinkInvitationRequest(invitationToken),
            request
        );

        verify(rateLimiter).enforce(
            eq("portal-invitation-link-ip"), eq("203.0.113.13"), eq(10),
            eq(java.time.Duration.ofMinutes(15))
        );
        verify(rateLimiter).enforce(
            eq("portal-invitation-link-account"), eq(accountId.toString()), eq(5),
            eq(java.time.Duration.ofHours(1))
        );
        verify(customerAuth).linkInvitationToExistingAccount(invitationToken, accountId);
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
