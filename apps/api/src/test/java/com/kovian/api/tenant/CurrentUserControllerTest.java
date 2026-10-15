package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.kovian.api.tenant.TenantAccessService.WorkspaceMembership;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@ExtendWith(MockitoExtension.class)
class CurrentUserControllerTest {
    @Mock TenantAccessService tenantAccess;
    @InjectMocks CurrentUserController controller;

    @Test
    void returnsOnlyWorkspacesResolvedForTheAuthenticatedIdentity() {
        var token = Jwt.withTokenValue("test")
            .header("alg", "none")
            .issuer("https://issuer.test")
            .subject("subject-123")
            .build();
        var authentication = new JwtAuthenticationToken(token);
        var membership = new WorkspaceMembership(
            UUID.fromString("00000000-0000-0000-0000-000000000001"),
            "studio-demo", "Studio Demo", "OWNER",
            UUID.fromString("00000000-0000-0000-0000-000000000002"));
        when(tenantAccess.listActiveMemberships(authentication)).thenReturn(List.of(membership));

        assertEquals(List.of(membership), controller.workspaces(authentication));
    }

    @Test
    void refusesMissingAuthentication() {
        when(tenantAccess.listActiveMemberships(null))
            .thenThrow(new AccessDeniedException("Authenticated identity is required."));

        assertThrows(AccessDeniedException.class, () -> controller.workspaces(null));
    }
}
