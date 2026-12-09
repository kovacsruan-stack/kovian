package com.kovian.api.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.desktop.WindowsDpapiCredentialVault;
import java.util.Map;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

class McpConnectionManagerTest {

    private McpSsrfProtectionValidator ssrfValidator;
    private McpOAuthService oauthService;
    private McpProtocolClient protocolClient;
    private McpDiscoveryService discoveryService;
    private McpToolRegistry toolRegistry;
    private McpPermissionService permissionService;
    private McpConnectionManager connectionManager;
    private WindowsDpapiCredentialVault credentialVault;
    private final UUID testTenantId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper();
        credentialVault = mock(WindowsDpapiCredentialVault.class);
        ssrfValidator = new McpSsrfProtectionValidator(false); // allowLocalLoopback = false
        oauthService = new McpOAuthService(credentialVault, ssrfValidator, mapper);
        protocolClient = new McpProtocolClient(mapper, ssrfValidator);
        discoveryService = new McpDiscoveryService(ssrfValidator, protocolClient, credentialVault, mapper);
        toolRegistry = new McpToolRegistry();
        permissionService = new McpPermissionService();
        connectionManager = new McpConnectionManager(
            discoveryService,
            oauthService,
            toolRegistry,
            permissionService,
            protocolClient,
            credentialVault
        );
    }

    @Test
    @DisplayName("Pre-seeded MFIT Personal connection is registered with transparent UNAVAILABLE_PENDING_AUTHORIZATION status")
    void preSeededMfitConnectionPresentsTransparentStatus() {
        var list = connectionManager.listConnections(testTenantId);
        assertFalse(list.isEmpty());
        var mfit = list.stream().filter(c -> c.name().equals("MFIT Personal")).findFirst();
        assertTrue(mfit.isPresent());
        assertEquals("MFIT Personal", mfit.get().name());
        assertEquals("https://mcp.mfitpersonal.com.br/mcp", mfit.get().serverUrl());
        assertEquals(McpConnectionStatus.UNAVAILABLE_PENDING_AUTHORIZATION, mfit.get().connectionStatus());
        assertEquals(0, mfit.get().discoveredToolsCount(), "Zero fake tools in unauthenticated MFIT");
    }

    @Test
    @SuppressWarnings("unchecked")
    @DisplayName("MFIT default connection is durably provisioned for database-backed tenants")
    void databaseBackedTenantReceivesDefaultMfitConnection() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        McpServerConnectionRecord expected = new McpServerConnectionRecord(
            UUID.nameUUIDFromBytes(("mfit-ref-" + testTenantId).getBytes(StandardCharsets.UTF_8)),
            testTenantId,
            "MFIT Personal",
            McpConnectionManager.MFIT_SERVER_URL,
            McpTransportType.STREAMABLE_HTTP,
            McpAuthType.OAUTH,
            McpConnectionStatus.UNAVAILABLE_PENDING_AUTHORIZATION,
            "PENDING_PROVIDER_AUTHORIZATION",
            "2024-11-05",
            0,
            0,
            null,
            "Awaiting provider authorization",
            Instant.now().toString(),
            Instant.now().toString()
        );
        when(jdbc.query(anyString(), any(RowMapper.class), eq(testTenantId))).thenReturn(List.of(expected));

        McpConnectionManager databaseManager = new McpConnectionManager(
            discoveryService, oauthService, toolRegistry, permissionService,
            protocolClient, credentialVault, jdbc, new ObjectMapper()
        );

        var connections = databaseManager.listConnections(testTenantId);

        assertEquals(1, connections.size());
        assertEquals(expected.id(), connections.get(0).id());
        assertEquals(McpConnectionStatus.UNAVAILABLE_PENDING_AUTHORIZATION, connections.get(0).connectionStatus());
        verify(jdbc).update(contains("INSERT INTO mcp_connections"), any(Object[].class));
    }
    @Test
    @DisplayName("SSRF validator strictly blocks non-HTTPS, private IPs, and cloud metadata endpoints")
    void ssrfValidatorProtectsInternalNetwork() {
        // HTTP remote blocked
        assertThrows(IllegalArgumentException.class, () -> ssrfValidator.validateMcpUrl("http://example.com/mcp"));

        // Cloud metadata blocked
        assertThrows(IllegalArgumentException.class, () -> ssrfValidator.validateMcpUrl("https://169.254.169.254/mcp"));

        // Localhost blocked in production mode
        assertThrows(IllegalArgumentException.class, () -> ssrfValidator.validateMcpUrl("https://localhost:8080/mcp"));

        // Valid HTTPS URL accepted
        ssrfValidator.validateMcpUrl("https://api.github.com");
    }

    @Test
    @DisplayName("PKCE S256 code challenge is correctly generated from code verifier")
    void pkceChallengeGenerationCompliesWithRfc7636() {
        String verifier = oauthService.generateCodeVerifier();
        assertNotNull(verifier);
        assertTrue(verifier.length() >= 43);

        String challenge = oauthService.computeCodeChallenge(verifier);
        assertNotNull(challenge);
        assertFalse(challenge.contains("=")); // URL-safe without padding
        assertFalse(challenge.contains("+"));
        assertFalse(challenge.contains("/"));
    }

    @Test
    @DisplayName("Tool risk classification correctly categorizes CRUD and mutating actions")
    void toolRiskClassificationAccuratelyMapsLevels() {
        assertEquals(McpToolRiskLevel.READ, protocolClient.classifyToolRisk("get_user", "", null));
        assertEquals(McpToolRiskLevel.READ, protocolClient.classifyToolRisk("search_exercises", "", null));
        assertEquals(McpToolRiskLevel.WRITE, protocolClient.classifyToolRisk("create_workout", "", null));
        assertEquals(McpToolRiskLevel.WRITE, protocolClient.classifyToolRisk("mfit_confirm_change", "", null));
        assertEquals(McpToolRiskLevel.SEND, protocolClient.classifyToolRisk("send_notification", "", null));
        assertEquals(McpToolRiskLevel.DELETE, protocolClient.classifyToolRisk("mfit_cancel_send", "", null));
        assertEquals(McpToolRiskLevel.ADMIN, protocolClient.classifyToolRisk("rotate_system_keys", "", null));
    }

    @Test
    @DisplayName("Permission service enforces human approval gate on mutating tools")
    void permissionServiceEnforcesApprovalOnMutations() {
        var mfit = connectionManager.listConnections(testTenantId).get(0);
        var writeTool = new McpDiscoveredToolRecord(
            UUID.randomUUID(),
            mfit.id(),
            "mfit_workouts",
            "Fichas de treino",
            Map.of("type", "object"),
            McpToolRiskLevel.WRITE,
            true,
            true,
            java.time.Instant.now().toString()
        );

        // Without approval -> blocked
        var unapproved = permissionService.evaluateToolExecution(mfit, writeTool, false);
        assertFalse(unapproved.authorized());
        assertTrue(unapproved.requiresHumanApproval());

        // With human approval -> authorized
        var approved = permissionService.evaluateToolExecution(mfit, writeTool, true);
        assertTrue(approved.authorized());
    }

    @Test
    @DisplayName("Read-only mode blocks all write and mutating operations regardless of approval")
    void readOnlyModeBlocksMutatingTools() {
        var mfit = connectionManager.listConnections(testTenantId).get(0);
        var writeTool = new McpDiscoveredToolRecord(
            UUID.randomUUID(),
            mfit.id(),
            "mfit_workouts",
            "Fichas de treino",
            Map.of("type", "object"),
            McpToolRiskLevel.WRITE,
            true,
            true,
            java.time.Instant.now().toString()
        );

        permissionService.setReadOnlyMode(mfit.id(), true);
        var res = permissionService.evaluateToolExecution(mfit, writeTool, true);
        assertFalse(res.authorized());
        assertTrue(res.rejectionReason().contains("Somente Leitura"));
    }
}
