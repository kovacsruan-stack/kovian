package com.kovian.api.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.desktop.WindowsDpapiCredentialVault;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

public class McpMultiTenantIsolationAndE2ETest {

    private static MockMcpTestServer mockServer;
    private static McpSsrfProtectionValidator ssrfValidator;
    private static WindowsDpapiCredentialVault credentialVault;
    private static McpOAuthService oauthService;
    private static McpProtocolClient protocolClient;
    private static McpDiscoveryService discoveryService;
    private static McpToolRegistry toolRegistry;
    private static McpPermissionService permissionService;
    private static McpConnectionManager connectionManager;

    @BeforeAll
    static void setUp() throws Exception {
        mockServer = new MockMcpTestServer();
        mockServer.start();

        // Allow loopback for integration testing on 127.0.0.1
        ssrfValidator = new McpSsrfProtectionValidator(true);
        credentialVault = new WindowsDpapiCredentialVault();
        ObjectMapper mapper = new ObjectMapper();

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

    @AfterAll
    static void tearDown() {
        if (mockServer != null) {
            mockServer.stop();
        }
    }

    @Test
    @DisplayName("Isolamento estrito entre Tenant A e Tenant B para listagem, consulta, alteração e deleção")
    void shouldEnforceStrictMultiTenantIsolation() {
        UUID tenantA = UUID.randomUUID();
        UUID tenantB = UUID.randomUUID();

        // Tenant A creates a connection
        McpServerConnectionRecord connA = connectionManager.registerConnection(
            tenantA,
            "Server Tenant A",
            mockServer.getServerUrl(),
            McpTransportType.STREAMABLE_HTTP,
            McpAuthType.NONE
        );

        // Tenant B creates a connection
        McpServerConnectionRecord connB = connectionManager.registerConnection(
            tenantB,
            "Server Tenant B",
            mockServer.getServerUrl(),
            McpTransportType.STREAMABLE_HTTP,
            McpAuthType.NONE
        );

        assertNotNull(connA);
        assertNotNull(connB);
        assertNotEquals(connA.id(), connB.id());

        // 1. Tenant A listConnections sees ONLY connA
        List<McpServerConnectionRecord> listA = connectionManager.listConnections(tenantA);
        assertTrue(listA.stream().anyMatch(c -> c.id().equals(connA.id())), "Tenant A must see its own connection");
        assertFalse(listA.stream().anyMatch(c -> c.id().equals(connB.id())), "Tenant A must NEVER see Tenant B's connection");

        // 2. Tenant B listConnections sees ONLY connB
        List<McpServerConnectionRecord> listB = connectionManager.listConnections(tenantB);
        assertTrue(listB.stream().anyMatch(c -> c.id().equals(connB.id())), "Tenant B must see its own connection");
        assertFalse(listB.stream().anyMatch(c -> c.id().equals(connA.id())), "Tenant B must NEVER see Tenant A's connection");

        // 3. Tenant A querying connB returns 404 NOT_FOUND
        assertThrows(ResponseStatusException.class, () ->
            connectionManager.requireConnectionOwnership(tenantA, connB.id())
        );

        // 4. Tenant A cannot list tools of connB
        assertThrows(ResponseStatusException.class, () ->
            connectionManager.listTools(tenantA, connB.id())
        );

        // 5. Tenant A cannot update tool permission of connB
        assertThrows(ResponseStatusException.class, () ->
            connectionManager.updateToolStatus(tenantA, connB.id(), "test_health", false, true)
        );

        // 6. Tenant A cannot call tools on connB
        assertThrows(ResponseStatusException.class, () ->
            connectionManager.callTool(tenantA, connB.id(), "test_health", Collections.emptyMap(), false)
        );

        // 7. Tenant A cannot disconnect connB
        assertThrows(ResponseStatusException.class, () ->
            connectionManager.disconnect(tenantA, connB.id())
        );

        // 8. Tenant A cannot remove connB
        assertThrows(ResponseStatusException.class, () ->
            connectionManager.removeConnection(tenantA, connB.id())
        );

        // Verify connB is still intact for Tenant B
        Optional<McpServerConnectionRecord> connBStillExists = connectionManager.findConnectionByTenant(tenantB, connB.id());
        assertTrue(connBStillExists.isPresent(), "Tenant B's connection must remain unaffected");
    }

    @Test
    @DisplayName("Ciclo completo MCP: Initialize, Tools/list, Schemas, Execução e Portões de Aprovação")
    void shouldExecuteFullMcpLifecycleWithTestServer() {
        UUID tenantId = UUID.randomUUID();

        McpServerConnectionRecord conn = connectionManager.registerConnection(
            tenantId,
            "Homologation MCP Server",
            mockServer.getServerUrl(),
            McpTransportType.STREAMABLE_HTTP,
            McpAuthType.NONE
        );

        assertEquals(McpConnectionStatus.CONNECTED, conn.connectionStatus());
        assertEquals("2024-11-05", conn.protocolVersion());
        assertTrue(conn.discoveredToolsCount() >= 5, "Must discover at least 5 tools from mock server");

        // List tools
        List<McpDiscoveredToolRecord> tools = connectionManager.listTools(tenantId, conn.id());
        assertEquals(5, tools.size());

        McpDiscoveredToolRecord healthTool = tools.stream()
            .filter(t -> t.toolName().equals("test_health"))
            .findFirst().orElseThrow();
        assertEquals(McpToolRiskLevel.READ, healthTool.riskLevel());
        assertFalse(healthTool.requiresHumanApproval());

        McpDiscoveredToolRecord createTool = tools.stream()
            .filter(t -> t.toolName().equals("test_create_item"))
            .findFirst().orElseThrow();
        assertEquals(McpToolRiskLevel.WRITE, createTool.riskLevel());
        assertTrue(createTool.requiresHumanApproval(), "Write tool must require human approval by default");

        // 1. Execute read tool without approval -> Succeeds
        McpProtocolClient.McpToolCallResult healthRes = connectionManager.callTool(
            tenantId, conn.id(), "test_health", Collections.emptyMap(), false
        );
        assertTrue(healthRes.success());
        assertFalse(healthRes.isError());
        assertTrue(healthRes.rawOutput().contains("Executed mock tool: test_health successfully"));

        // 2. Execute write tool WITHOUT approval -> Throws PRECONDITION_REQUIRED
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
            connectionManager.callTool(tenantId, conn.id(), "test_create_item", Map.of("title", "New Item"), false)
        );
        assertEquals(428, ex.getStatusCode().value(), "Must return HTTP 428 Precondition Required");

        // 3. Execute write tool WITH approval -> Succeeds
        McpProtocolClient.McpToolCallResult createRes = connectionManager.callTool(
            tenantId, conn.id(), "test_create_item", Map.of("title", "New Item"), true
        );
        assertTrue(createRes.success());
        assertTrue(createRes.rawOutput().contains("Executed mock tool: test_create_item successfully"));

        // 4. Set Read-Only Mode on connection -> All write executions are blocked with FORBIDDEN
        permissionService.setReadOnlyMode(conn.id(), true);
        ResponseStatusException roEx = assertThrows(ResponseStatusException.class, () ->
            connectionManager.callTool(tenantId, conn.id(), "test_create_item", Map.of("title", "New Item"), true)
        );
        assertEquals(403, roEx.getStatusCode().value(), "Read-only mode must return HTTP 403 Forbidden");
    }

    @Test
    @DisplayName("Troca real de authorization code por token OAuth e persistência no cofre")
    void shouldExecuteRealOAuthTokenExchangeAndStoreInVault() {
        UUID connectionId = UUID.randomUUID();
        String tokenEndpoint = "http://127.0.0.1:" + mockServer.getPort() + "/oauth/token";

        McpOAuthService.TokenExchangeResult result = oauthService.executeTokenExchange(
            tokenEndpoint,
            "kovian-desktop",
            "http://127.0.0.1:0/callback",
            "mock-auth-code-123",
            "mock-code-verifier-456"
        );

        assertTrue(result.success(), "Token exchange must succeed with mock endpoint");
        assertNotNull(result.accessToken(), "Access token must be present");
        assertEquals("valid-test-mcp-token", result.accessToken());
        assertNotNull(result.refreshToken(), "Refresh token must be present");

        // Verify storage in vault
        oauthService.storeConnectionTokens(connectionId, result.accessToken(), result.refreshToken());
        assertTrue(oauthService.hasValidToken(connectionId), "Vault must confirm valid token stored");

        // Test refresh token
        McpOAuthService.TokenExchangeResult refreshed = oauthService.refreshToken(
            connectionId, tokenEndpoint, "kovian-desktop"
        );
        assertTrue(refreshed.success(), "Token refresh must succeed");
        assertNotNull(refreshed.accessToken());

        // Test purge / revocation
        oauthService.purgeConnectionTokens(connectionId);
        assertFalse(oauthService.hasValidToken(connectionId), "Tokens must be gone after purge");
    }

    @Test
    @DisplayName("Descoberta do servidor MFIT Personal reporta UNAVAILABLE_PENDING_AUTHORIZATION sem ferramentas fictícias")
    void shouldReportMfitAsUnavailableWithoutFakeTools() {
        UUID testConnId = UUID.randomUUID();
        McpDiscoveryService.DiscoveryResult res = discoveryService.discoverServer(
            testConnId,
            "https://mcp.mfitpersonal.com.br/mcp"
        );

        assertEquals(McpConnectionStatus.UNAVAILABLE_PENDING_AUTHORIZATION, res.status());
        assertEquals(0, res.discoveredTools().size(), "Must NOT return fake tools for unauthenticated MFIT");
        assertTrue(res.errorMessage().contains("Servidor oficial identificado na auditoria Claude"));
    }
}
