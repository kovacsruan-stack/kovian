package com.kovian.api.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.desktop.WindowsDpapiCredentialVault;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
