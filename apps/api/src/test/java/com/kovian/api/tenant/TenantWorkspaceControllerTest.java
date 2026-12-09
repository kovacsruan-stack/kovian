package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService.WorkspaceMembership;
import com.kovian.api.tenant.TenantWorkspaceController.WorkspaceMembershipView;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@ExtendWith(MockitoExtension.class)
class TenantWorkspaceControllerTest {
    private static final String ISSUER = "https://identity.example";
    private static final String SUBJECT = "oidc-user-123";

    @Mock
    private TenantAccessService tenantAccess;

    private TenantWorkspaceController controller;
    private JwtAuthenticationToken authentication;

    @BeforeEach
    void setUp() {
        controller = new TenantWorkspaceController(tenantAccess);

        Instant now = Instant.now();
        Jwt token = Jwt.withTokenValue("test-token")
            .header("alg", "none")
            .issuer(ISSUER)
            .subject(SUBJECT)
            .issuedAt(now)
            .expiresAt(now.plusSeconds(300))
            .build();
        authentication = new JwtAuthenticationToken(token);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsOnlyMembershipsResolvedByTenantAccessService() {
        UUID tenantId = UUID.randomUUID();
        UUID membershipId = UUID.randomUUID();
        WorkspaceMembership expected = new WorkspaceMembership(
            tenantId, "studio-one", "Studio One", "OWNER", membershipId
        );
        when(tenantAccess.listActiveMemberships(authentication)).thenReturn(List.of(expected));

        assertEquals(
            List.of(new WorkspaceMembershipView(tenantId, "studio-one", "Studio One", "OWNER", membershipId)),
            controller.listWorkspaces()
        );

        verify(tenantAccess).listActiveMemberships(authentication);
    }

    @Test
    void deniesRequestsWithoutValidatedJwtAndDoesNotResolveWorkspaces() {
        SecurityContextHolder.clearContext();

        assertThrows(AccessDeniedException.class, controller::listWorkspaces);
        verifyNoInteractions(tenantAccess);
    }
}
