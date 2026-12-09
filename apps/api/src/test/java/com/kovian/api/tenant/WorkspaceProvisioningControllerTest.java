package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class WorkspaceProvisioningControllerTest {
    @Mock JdbcTemplate jdbc;
    private WorkspaceProvisioningController controller;

    @BeforeEach
    void setUp() {
        controller = new WorkspaceProvisioningController(jdbc);
    }

    @Test
    void refusesProvisioningWithoutVerifiedEmailBeforeDatabaseMutation() {
        Jwt jwt = token(false);
        var request = new WorkspaceProvisioningController.CreateWorkspaceRequest(
            "Studio Demo", UUID.randomUUID().toString(), "FITNESS",
            "America/Sao_Paulo", null, null);
        try {
            controller.createWorkspace(new JwtAuthenticationToken(jwt), request);
            fail("Unverified email must not provision a workspace");
        } catch (ResponseStatusException exception) {
            assertEquals(403, exception.getStatusCode().value());
        }
        verifyNoInteractions(jdbc);
    }

    @Test
    void rejectsUnsupportedBusinessTypeBeforeDatabaseMutation() {
        Jwt jwt = token(true);
        var request = new WorkspaceProvisioningController.CreateWorkspaceRequest(
            "Studio Demo", UUID.randomUUID().toString(), "SUPER_ADMIN",
            "America/Sao_Paulo", null, null);
        try {
            controller.createWorkspace(new JwtAuthenticationToken(jwt), request);
            fail("Unsupported business type must be rejected");
        } catch (ResponseStatusException exception) {
            assertEquals(400, exception.getStatusCode().value());
        }
        verifyNoInteractions(jdbc);
    }

    @Test
    void rejectsInvalidTimezoneBeforeDatabaseMutation() {
        Jwt jwt = token(true);
        var request = new WorkspaceProvisioningController.CreateWorkspaceRequest(
            "Studio Demo", UUID.randomUUID().toString(), "FITNESS",
            "Mars/Olympus", null, null);
        try {
            controller.createWorkspace(new JwtAuthenticationToken(jwt), request);
            fail("Invalid timezone must be rejected");
        } catch (ResponseStatusException exception) {
            assertEquals(400, exception.getStatusCode().value());
        }
        verifyNoInteractions(jdbc);
    }

    @Test
    void establishesTransactionLocalOidcIdentityBeforeRlsProtectedUserQueries() {
        Jwt jwt = token(true);
        String issuer = jwt.getIssuer().toString();
        String subject = jwt.getSubject();
        String idempotencyKey = UUID.randomUUID().toString();
        var request = new WorkspaceProvisioningController.CreateWorkspaceRequest(
            "Studio Demo", idempotencyKey, "FITNESS", "America/Sao_Paulo", null, null);

        when(jdbc.queryForObject(
            "SELECT set_config('kovian.auth_issuer', ?, true)", String.class, issuer)).thenReturn(issuer);
        when(jdbc.queryForObject(
            "SELECT set_config('kovian.auth_subject', ?, true)", String.class, subject)).thenReturn(subject);
        when(jdbc.queryForObject(
            contains("pg_advisory_xact_lock"), eq(Integer.class), eq(issuer), eq(subject))).thenReturn(1);

        assertThrows(IllegalStateException.class,
            () -> controller.createWorkspace(new JwtAuthenticationToken(jwt), request));

        var ordered = inOrder(jdbc);
        ordered.verify(jdbc).queryForObject(
            "SELECT set_config('kovian.auth_issuer', ?, true)", String.class, issuer);
        ordered.verify(jdbc).queryForObject(
            "SELECT set_config('kovian.auth_subject', ?, true)", String.class, subject);
        ordered.verify(jdbc).queryForObject(
            contains("pg_advisory_xact_lock"), eq(Integer.class), eq(issuer), eq(subject));
        ordered.verify(jdbc).query(
            contains("FROM workspace_provisioning_requests"), any(RowMapper.class), eq(issuer), eq(subject), eq(idempotencyKey));
    }
    private static Jwt token(boolean emailVerified) {
        Instant now = Instant.now();
        return Jwt.withTokenValue("test-token")
            .header("alg", "none")
            .issuer("https://id.example.test")
            .subject("user-" + UUID.randomUUID())
            .issuedAt(now)
            .expiresAt(now.plusSeconds(600))
            .claim("email", "owner@example.test")
            .claim("email_verified", emailVerified)
            .claim("name", "Owner Example")
            .build();
    }
}
