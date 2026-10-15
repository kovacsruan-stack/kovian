package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class TenantTeamInvitationControllerTest {
    @Mock JdbcTemplate jdbc;
    @Mock TenantAccessService tenantAccess;

    private TenantTeamInvitationController controller;
    private final UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000411");
    private final UUID membershipId = UUID.fromString("00000000-0000-0000-0000-000000000422");

    @BeforeEach
    void setUp() {
        controller = new TenantTeamInvitationController(jdbc, tenantAccess);
    }

    @Test
    void cannotInviteOwnerOrAdminThroughSelfService() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "OWNER", membershipId));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.create(null, "atelier-demo",
                new TenantTeamInvitationController.CreateInvitationRequest("new@example.com", "OWNER"), new MockHttpServletResponse()));

        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void managerCannotCreateInvitation() {
        when(tenantAccess.resolveActiveMembership(any(), eq("atelier-demo")))
            .thenReturn(new TenantMembership(tenantId, "atelier-demo", "MANAGER", membershipId));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.create(null, "atelier-demo",
                new TenantTeamInvitationController.CreateInvitationRequest("new@example.com", "STAFF"), new MockHttpServletResponse()));

        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void invitationRedemptionRequiresVerifiedEmailClaimBeforeDatabaseAccess() {
        Jwt jwt = Jwt.withTokenValue("test-token")
            .header("alg", "none")
            .issuer("https://issuer.example/realm")
            .subject("subject-1")
            .claim("email", "new@example.com")
            .claim("email_verified", false)
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(300))
            .build();
        JwtAuthenticationToken authentication = new JwtAuthenticationToken(jwt);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.redeem(authentication,
                new TenantTeamInvitationController.RedeemInvitationRequest("a".repeat(43))));

        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }

    @Test
    void invitationRedemptionRequiresIssuerAndSubject() {
        Jwt jwt = Jwt.withTokenValue("test-token")
            .header("alg", "none")
            .subject("subject-1")
            .claim("email", "new@example.com")
            .claim("email_verified", true)
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(300))
            .build();

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> controller.redeem(new JwtAuthenticationToken(jwt),
                new TenantTeamInvitationController.RedeemInvitationRequest("a".repeat(43))));

        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(jdbc);
    }
}
