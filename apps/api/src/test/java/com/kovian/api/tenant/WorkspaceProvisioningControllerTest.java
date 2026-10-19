package com.kovian.api.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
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
