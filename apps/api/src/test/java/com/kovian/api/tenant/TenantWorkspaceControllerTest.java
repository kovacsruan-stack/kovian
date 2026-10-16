package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.kovian.api.tenant.TenantWorkspaceController.WorkspaceMembershipView;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class TenantWorkspaceControllerTest {
    private static final String ISSUER = "https://identity.example";
    private static final String SUBJECT = "oidc-user-123";
    private final JdbcTemplate jdbc = org.mockito.Mockito.mock(JdbcTemplate.class);
    private final TenantWorkspaceController controller = new TenantWorkspaceController(jdbc);

    @BeforeEach
    void authenticateValidatedIdentity() {
        Instant now = Instant.now();
        Jwt token = Jwt.withTokenValue("test-token")
            .header("alg", "none")
            .issuer(ISSUER)
            .subject(SUBJECT)
            .issuedAt(now)
            .expiresAt(now.plusSeconds(300))
            .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(token));
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsOnlyActiveWorkspacesForJwtIssuerAndSubject() {
        UUID tenantId = UUID.randomUUID();
        UUID membershipId = UUID.randomUUID();
        WorkspaceMembershipView expected =
            new WorkspaceMembershipView(tenantId, "studio-one", "Studio One", "OWNER", membershipId);
        doAnswer(invocation -> List.of(expected))
            .when(jdbc).query(anyString(), any(RowMapper.class), eq(ISSUER), eq(SUBJECT));

        assertEquals(List.of(expected), controller.listWorkspaces());
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).query(sql.capture(), any(RowMapper.class), eq(ISSUER), eq(SUBJECT));
        assertTrue(sql.getValue().contains("u.identity_issuer = ?"));
        assertTrue(sql.getValue().contains("u.external_subject = ?"));
        assertTrue(sql.getValue().contains("u.status = 'ACTIVE'"));
        assertTrue(sql.getValue().contains("m.status = 'ACTIVE'"));
        assertTrue(sql.getValue().contains("t.status = 'ACTIVE'"));
    }

    @Test
    void deniesRequestsWithoutValidatedJwtAndDoesNotQueryByClientSuppliedIdentity() {
        SecurityContextHolder.clearContext();

        assertThrows(AccessDeniedException.class, controller::listWorkspaces);
        verifyNoInteractions(jdbc);
    }
}
