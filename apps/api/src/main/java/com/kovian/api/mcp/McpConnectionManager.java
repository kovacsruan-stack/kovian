package com.kovian.api.mcp;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kovian.api.desktop.WindowsDpapiCredentialVault;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * Central orchestrator for generic MCP server connections with durable database persistence,
 * strict multi-tenant isolation, and true human-in-the-loop approval gates.
 */
@Service
public class McpConnectionManager {

    private static final Logger log = LoggerFactory.getLogger(McpConnectionManager.class);
    public static final String MFIT_SERVER_URL = "https://mcp.mfitpersonal.com.br/mcp";

    private final McpDiscoveryService discoveryService;
    private final McpOAuthService oauthService;
    private final McpToolRegistry toolRegistry;
    private final McpPermissionService permissionService;
    private final McpProtocolClient protocolClient;
    private final WindowsDpapiCredentialVault credentialVault;
    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    // In-memory tenant-partitioned fallback (only utilized when jdbcTemplate is null in unit tests)
    private final Map<UUID, Map<UUID, McpServerConnectionRecord>> inMemoryTenantConnections = new ConcurrentHashMap<>();
    private final Map<UUID, Map<UUID, McpApprovalRequestRecord>> inMemoryTenantApprovals = new ConcurrentHashMap<>();
    private final Map<UUID, List<McpToolExecutionLogRecord>> inMemoryTenantExecutionLogs = new ConcurrentHashMap<>();

    public McpConnectionManager(
        McpDiscoveryService discoveryService,
        McpOAuthService oauthService,
        McpToolRegistry toolRegistry,
        McpPermissionService permissionService,
        McpProtocolClient protocolClient,
        WindowsDpapiCredentialVault credentialVault
    ) {
        this(discoveryService, oauthService, toolRegistry, permissionService, protocolClient, credentialVault, null, new ObjectMapper());
    }

    @Autowired
    public McpConnectionManager(
        McpDiscoveryService discoveryService,
        McpOAuthService oauthService,
        McpToolRegistry toolRegistry,
        McpPermissionService permissionService,
        McpProtocolClient protocolClient,
        WindowsDpapiCredentialVault credentialVault,
        JdbcTemplate jdbcTemplate,
        ObjectMapper objectMapper
    ) {
        this.discoveryService = discoveryService;
        this.oauthService = oauthService;
        this.toolRegistry = toolRegistry;
        this.permissionService = permissionService;
        this.protocolClient = protocolClient;
        this.credentialVault = credentialVault;
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper != null ? objectMapper : new ObjectMapper();
    }

    public String computeArgumentsHash(Map<String, Object> arguments) {
        if (arguments == null || arguments.isEmpty()) {
            return "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"; // SHA-256 of empty string
        }
        try {
            // Sort keys to produce canonical representation
            Map<String, Object> sorted = new TreeMap<>(arguments);
            String json = objectMapper.writeValueAsString(sorted);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(json.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception ex) {
            throw new IllegalStateException("Falha ao calcular hash dos argumentos: " + ex.getMessage(), ex);
        }
    }

    /**
     * Finds a connection strictly validating tenant ownership.
     */
    public Optional<McpServerConnectionRecord> findConnectionByTenant(UUID tenantId, UUID connectionId) {
        if (tenantId == null || connectionId == null) {
            return Optional.empty();
        }

        if (jdbcTemplate != null) {
            try {
                List<McpServerConnectionRecord> list = jdbcTemplate.query("""
                    SELECT id, tenant_id, name, server_url, transport_type, auth_type,
                           connection_status, auth_status, protocol_version, discovered_tools_count,
                           discovered_resources_count, last_connected_at, last_error_message,
                           created_at, updated_at
                      FROM mcp_connections
                     WHERE tenant_id = ? AND id = ?
                    """,
                    (rs, idx) -> new McpServerConnectionRecord(
                        rs.getObject("id", UUID.class),
                        rs.getObject("tenant_id", UUID.class),
                        rs.getString("name"),
                        rs.getString("server_url"),
                        McpTransportType.valueOf(rs.getString("transport_type")),
                        McpAuthType.valueOf(rs.getString("auth_type")),
                        McpConnectionStatus.valueOf(rs.getString("connection_status")),
                        rs.getString("auth_status"),
                        rs.getString("protocol_version"),
                        rs.getInt("discovered_tools_count"),
                        rs.getInt("discovered_resources_count"),
                        rs.getTimestamp("last_connected_at") != null ? rs.getTimestamp("last_connected_at").toInstant().toString() : null,
                        rs.getString("last_error_message"),
                        rs.getTimestamp("created_at").toInstant().toString(),
                        rs.getTimestamp("updated_at").toInstant().toString()
                    ),
                    tenantId,
                    connectionId
                );
                return list.stream().findFirst();
            } catch (Exception ex) {
                log.error("Database connection lookup failed: {}", ex.getMessage());
                throw new IllegalStateException("Erro ao consultar conexão no banco de dados: " + ex.getMessage(), ex);
            }
        }

        Map<UUID, McpServerConnectionRecord> tenantMap = inMemoryTenantConnections.get(tenantId);
        return tenantMap != null ? Optional.ofNullable(tenantMap.get(connectionId)) : Optional.empty();
    }

    /**
     * Enforces connection ownership. Throws NOT_FOUND if the connection does not belong to the tenant.
     */
    public McpServerConnectionRecord requireConnectionOwnership(UUID tenantId, UUID connectionId) {
        return findConnectionByTenant(tenantId, connectionId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conexão MCP não encontrada neste workspace."));
    }

    /**
     * Lists all connections belonging exclusively to the specified tenant.
     */
    public List<McpServerConnectionRecord> listConnections(UUID tenantId) {
        if (tenantId == null) {
            throw new IllegalArgumentException("tenantId é obrigatório para listar conexões.");
        }

        if (jdbcTemplate != null) {
            try {
                ensureDefaultMfitConnection(tenantId);
                return jdbcTemplate.query("""
                    SELECT id, tenant_id, name, server_url, transport_type, auth_type,
                           connection_status, auth_status, protocol_version, discovered_tools_count,
                           discovered_resources_count, last_connected_at, last_error_message,
                           created_at, updated_at
                      FROM mcp_connections
                     WHERE tenant_id = ?
                     ORDER BY created_at ASC
                    """,
                    (rs, idx) -> new McpServerConnectionRecord(
                        rs.getObject("id", UUID.class),
                        rs.getObject("tenant_id", UUID.class),
                        rs.getString("name"),
                        rs.getString("server_url"),
                        McpTransportType.valueOf(rs.getString("transport_type")),
                        McpAuthType.valueOf(rs.getString("auth_type")),
                        McpConnectionStatus.valueOf(rs.getString("connection_status")),
                        rs.getString("auth_status"),
                        rs.getString("protocol_version"),
                        rs.getInt("discovered_tools_count"),
                        rs.getInt("discovered_resources_count"),
                        rs.getTimestamp("last_connected_at") != null ? rs.getTimestamp("last_connected_at").toInstant().toString() : null,
                        rs.getString("last_error_message"),
                        rs.getTimestamp("created_at").toInstant().toString(),
                        rs.getTimestamp("updated_at").toInstant().toString()
                    ),
                    tenantId
                );
            } catch (Exception ex) {
                log.error("Database listing failed: {}", ex.getMessage());
                throw new IllegalStateException("Erro ao listar conexões no banco de dados: " + ex.getMessage(), ex);
            }
        }

        Map<UUID, McpServerConnectionRecord> tenantMap = inMemoryTenantConnections.computeIfAbsent(tenantId, k -> {
            Map<UUID, McpServerConnectionRecord> initial = new ConcurrentHashMap<>();
            McpServerConnectionRecord mfit = seedTenantMfitRecord(tenantId);
            initial.put(mfit.id(), mfit);
            return initial;
        });

        return new ArrayList<>(tenantMap.values());
    }

    private void ensureDefaultMfitConnection(UUID tenantId) {
        UUID connectionId = UUID.nameUUIDFromBytes(
            ("mfit-ref-" + tenantId).getBytes(StandardCharsets.UTF_8)
        );

        jdbcTemplate.update("""
            INSERT INTO mcp_connections (
                id, tenant_id, name, server_url, transport_type, auth_type,
                connection_status, auth_status, protocol_version,
                discovered_tools_count, discovered_resources_count, created_at, updated_at
            )
            SELECT ?, ?, 'MFIT Personal', ?, 'STREAMABLE_HTTP', 'OAUTH',
                   'UNAVAILABLE_PENDING_AUTHORIZATION', 'PENDING_PROVIDER_AUTHORIZATION',
                   '2024-11-05', 0, 0, now(), now()
             WHERE NOT EXISTS (
                 SELECT 1
                   FROM mcp_connections
                  WHERE tenant_id = ?
                    AND lower(server_url) = lower(?)
             )
            ON CONFLICT (tenant_id, id) DO NOTHING
            """,
            connectionId,
            tenantId,
            MFIT_SERVER_URL,
            tenantId,
            MFIT_SERVER_URL
        );
    }
    private McpServerConnectionRecord seedTenantMfitRecord(UUID tenantId) {
        UUID connId = UUID.nameUUIDFromBytes(("mfit-ref-" + tenantId.toString()).getBytes(StandardCharsets.UTF_8));
        Instant now = Instant.now();
        return new McpServerConnectionRecord(
            connId,
            tenantId,
            "MFIT Personal",
            MFIT_SERVER_URL,
            McpTransportType.STREAMABLE_HTTP,
            McpAuthType.OAUTH,
            McpConnectionStatus.UNAVAILABLE_PENDING_AUTHORIZATION,
            "PENDING_PROVIDER_AUTHORIZATION",
            "2024-11-05",
            0,
            0,
            null,
            "Servidor oficial identificado na auditoria Claude (8 ferramentas, 31 operações catalogadas). O servidor requer autenticação do provedor, mas não disponibiliza endpoints públicos de autorização OAuth para clientes independentes fora do Claude/ChatGPT.",
            now.toString(),
            now.toString()
        );
    }

    public McpServerConnectionRecord registerConnection(
        UUID tenantId,
        String name,
        String serverUrl,
        McpTransportType transportType,
        McpAuthType authType
    ) {
        if (tenantId == null) {
            throw new IllegalArgumentException("tenantId é obrigatório para registrar uma conexão MCP.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("O nome da conexão MCP é obrigatório.");
        }
        if (serverUrl == null || serverUrl.isBlank()) {
            throw new IllegalArgumentException("A URL do servidor MCP é obrigatória.");
        }

        UUID id = UUID.randomUUID();
        Instant now = Instant.now();

        McpServerConnectionRecord initial = new McpServerConnectionRecord(
            id,
            tenantId,
            name.trim(),
            serverUrl.trim(),
            transportType != null ? transportType : McpTransportType.AUTO_DETECT,
            authType != null ? authType : McpAuthType.AUTO_DETECT,
            McpConnectionStatus.DISCOVERING,
            "DISCOVERING",
            null,
            0,
            0,
            null,
            null,
            now.toString(),
            now.toString()
        );

        saveConnectionRecord(initial);
        return triggerDiscovery(tenantId, id);
    }

    public McpServerConnectionRecord triggerDiscovery(UUID tenantId, UUID connectionId) {
        McpServerConnectionRecord existing = requireConnectionOwnership(tenantId, connectionId);

        McpDiscoveryService.DiscoveryResult result = discoveryService.discoverServer(connectionId, existing.serverUrl());

        toolRegistry.registerTools(tenantId, connectionId, result.discoveredTools());

        Instant now = Instant.now();
        McpServerConnectionRecord updated = new McpServerConnectionRecord(
            existing.id(),
            existing.tenantId(),
            existing.name(),
            existing.serverUrl(),
            result.transportType(),
            result.detectedAuthType(),
            result.status(),
            result.status() == McpConnectionStatus.CONNECTED ? "AUTHENTICATED" : result.status().name(),
            result.protocolVersion(),
            result.discoveredTools().size(),
            result.discoveredResourcesCount(),
            result.status() == McpConnectionStatus.CONNECTED ? now.toString() : existing.lastConnectedAt(),
            result.errorMessage(),
            existing.createdAt(),
            now.toString()
        );

        saveConnectionRecord(updated);
        saveToolsRecords(tenantId, connectionId, result.discoveredTools());
        return updated;
    }

    public McpOAuthService.OAuthInitiationResult initiateOAuth(UUID tenantId, UUID connectionId) throws Exception {
        McpServerConnectionRecord conn = requireConnectionOwnership(tenantId, connectionId);
        return oauthService.initiateOAuthFlow(connectionId, conn.serverUrl(), null, null, "kovian-desktop", "mcp.tools");
    }

    public List<McpDiscoveredToolRecord> listTools(UUID tenantId, UUID connectionId) {
        requireConnectionOwnership(tenantId, connectionId);

        if (jdbcTemplate != null) {
            try {
                List<McpDiscoveredToolRecord> dbTools = jdbcTemplate.query("""
                    SELECT id, connection_id, tool_name, description, input_schema_json,
                           risk_level, enabled, requires_human_approval, created_at
                      FROM mcp_discovered_tools
                     WHERE tenant_id = ? AND connection_id = ?
                     ORDER BY tool_name ASC
                    """,
                    (rs, idx) -> {
                        Map<String, Object> schemaMap;
                        try {
                            schemaMap = objectMapper.readValue(rs.getString("input_schema_json"), new TypeReference<Map<String, Object>>() {});
                        } catch (Exception ex) {
                            schemaMap = Map.of("type", "object");
                        }
                        return new McpDiscoveredToolRecord(
                            rs.getObject("id", UUID.class),
                            rs.getObject("connection_id", UUID.class),
                            rs.getString("tool_name"),
                            rs.getString("description"),
                            schemaMap,
                            McpToolRiskLevel.valueOf(rs.getString("risk_level")),
                            rs.getBoolean("enabled"),
                            rs.getBoolean("requires_human_approval"),
                            rs.getTimestamp("created_at").toInstant().toString()
                        );
                    },
                    tenantId,
                    connectionId
                );
                if (!dbTools.isEmpty()) {
                    return dbTools;
                }
            } catch (Exception ex) {
                log.error("Database tools lookup failed: {}", ex.getMessage());
                throw new IllegalStateException("Erro ao consultar ferramentas no banco de dados: " + ex.getMessage(), ex);
            }
        }

        return toolRegistry.listTools(tenantId, connectionId);
    }

    public boolean updateToolStatus(UUID tenantId, UUID connectionId, String toolName, boolean enabled, boolean requiresHumanApproval) {
        requireConnectionOwnership(tenantId, connectionId);

        if (jdbcTemplate != null) {
            try {
                int updated = jdbcTemplate.update("""
                    UPDATE mcp_discovered_tools
                       SET enabled = ?, requires_human_approval = ?, updated_at = NOW()
                     WHERE tenant_id = ? AND connection_id = ? AND tool_name = ?
                    """,
                    enabled,
                    requiresHumanApproval,
                    tenantId,
                    connectionId,
                    toolName
                );
                if (updated > 0) {
                    toolRegistry.updateToolStatus(tenantId, connectionId, toolName, enabled, requiresHumanApproval);
                    return true;
                }
            } catch (Exception ex) {
                log.error("Database tool status update failed: {}", ex.getMessage());
                throw new IllegalStateException("Erro ao atualizar status da ferramenta no banco de dados: " + ex.getMessage(), ex);
            }
        }

        return toolRegistry.updateToolStatus(tenantId, connectionId, toolName, enabled, requiresHumanApproval);
    }

    // =========================================================================
    // TRUE HUMAN-IN-THE-LOOP APPROVAL WORKFLOW
    // =========================================================================

    public McpApprovalRequestRecord createApprovalRequest(
        UUID tenantId,
        UUID connectionId,
        String toolName,
        Map<String, Object> arguments,
        String requestedBy
    ) {
        requireConnectionOwnership(tenantId, connectionId);

        McpDiscoveredToolRecord tool = listTools(tenantId, connectionId).stream()
            .filter(t -> t.toolName().equalsIgnoreCase(toolName))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ferramenta '" + toolName + "' não encontrada nesta conexão."));

        UUID reqId = UUID.randomUUID();
        String argsHash = computeArgumentsHash(arguments);
        String argsJson;
        try {
            argsJson = objectMapper.writeValueAsString(arguments != null ? arguments : Collections.emptyMap());
        } catch (Exception ex) {
            argsJson = "{}";
        }
        Instant now = Instant.now();
        Instant expiresAt = now.plus(Duration.ofMinutes(15)); // 15-minute expiration window

        McpApprovalRequestRecord record = new McpApprovalRequestRecord(
            reqId,
            tenantId,
            connectionId,
            tool.toolName(),
            argsHash,
            argsJson,
            tool.riskLevel().name(),
            requestedBy != null ? requestedBy : "system",
            null,
            "PENDING",
            expiresAt,
            null,
            now
        );

        if (jdbcTemplate != null) {
            try {
                jdbcTemplate.update("""
                    INSERT INTO mcp_approval_requests (
                        id, tenant_id, connection_id, tool_name, arguments_hash,
                        arguments_json, risk_level, requested_by, status, expires_at, created_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'PENDING', ?, ?)
                    """,
                    record.id(),
                    record.tenantId(),
                    record.connectionId(),
                    record.toolName(),
                    record.argumentsHash(),
                    record.argumentsJson(),
                    record.riskLevel(),
                    record.requestedBy(),
                    Timestamp.from(record.expiresAt()),
                    Timestamp.from(record.createdAt())
                );
            } catch (Exception ex) {
                log.error("Failed saving approval request to database: {}", ex.getMessage());
                throw new IllegalStateException("Falha ao registrar solicitação de aprovação no banco de dados: " + ex.getMessage(), ex);
            }
        } else {
            inMemoryTenantApprovals
                .computeIfAbsent(tenantId, k -> new ConcurrentHashMap<>())
                .put(reqId, record);
        }

        return record;
    }

    public Optional<McpApprovalRequestRecord> findApprovalRequest(UUID tenantId, UUID requestId) {
        if (tenantId == null || requestId == null) return Optional.empty();

        if (jdbcTemplate != null) {
            try {
                List<McpApprovalRequestRecord> list = jdbcTemplate.query("""
                    SELECT id, tenant_id, connection_id, tool_name, arguments_hash,
                           arguments_json, risk_level, requested_by, approved_by,
                           status, expires_at, consumed_at, created_at
                      FROM mcp_approval_requests
                     WHERE tenant_id = ? AND id = ?
                    """,
                    (rs, idx) -> new McpApprovalRequestRecord(
                        rs.getObject("id", UUID.class),
                        rs.getObject("tenant_id", UUID.class),
                        rs.getObject("connection_id", UUID.class),
                        rs.getString("tool_name"),
                        rs.getString("arguments_hash"),
                        rs.getString("arguments_json"),
                        rs.getString("risk_level"),
                        rs.getString("requested_by"),
                        rs.getString("approved_by"),
                        rs.getString("status"),
                        rs.getTimestamp("expires_at").toInstant(),
                        rs.getTimestamp("consumed_at") != null ? rs.getTimestamp("consumed_at").toInstant() : null,
                        rs.getTimestamp("created_at").toInstant()
                    ),
                    tenantId,
                    requestId
                );
                return list.stream().findFirst();
            } catch (Exception ex) {
                log.error("Failed querying approval request from DB: {}", ex.getMessage());
                throw new IllegalStateException("Erro ao consultar solicitação de aprovação no banco: " + ex.getMessage(), ex);
            }
        }

        Map<UUID, McpApprovalRequestRecord> tenantMap = inMemoryTenantApprovals.get(tenantId);
        return tenantMap != null ? Optional.ofNullable(tenantMap.get(requestId)) : Optional.empty();
    }

    public McpApprovalRequestRecord approveRequest(UUID tenantId, UUID requestId, String approvedBy) {
        McpApprovalRequestRecord req = findApprovalRequest(tenantId, requestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitação de aprovação não encontrada."));

        if (!"PENDING".equalsIgnoreCase(req.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A solicitação não está mais pendente (status: " + req.status() + ").");
        }
        if (req.expiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "A solicitação de aprovação expirou e não pode mais ser autorizada.");
        }

        McpApprovalRequestRecord approved = new McpApprovalRequestRecord(
            req.id(),
            req.tenantId(),
            req.connectionId(),
            req.toolName(),
            req.argumentsHash(),
            req.argumentsJson(),
            req.riskLevel(),
            req.requestedBy(),
            approvedBy != null ? approvedBy : "operator",
            "APPROVED",
            req.expiresAt(),
            null,
            req.createdAt()
        );

        if (jdbcTemplate != null) {
            try {
                jdbcTemplate.update("""
                    UPDATE mcp_approval_requests
                       SET status = 'APPROVED', approved_by = ?, updated_at = NOW()
                     WHERE tenant_id = ? AND id = ?
                    """,
                    approved.approvedBy(),
                    tenantId,
                    requestId
                );
            } catch (Exception ex) {
                log.error("Failed approving request in DB: {}", ex.getMessage());
                throw new IllegalStateException("Falha ao registrar aprovação no banco de dados: " + ex.getMessage(), ex);
            }
        } else {
            inMemoryTenantApprovals.get(tenantId).put(requestId, approved);
        }

        return approved;
    }

    public McpApprovalRequestRecord rejectRequest(UUID tenantId, UUID requestId, String rejectedBy) {
        McpApprovalRequestRecord req = findApprovalRequest(tenantId, requestId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitação de aprovação não encontrada."));

        McpApprovalRequestRecord rejected = new McpApprovalRequestRecord(
            req.id(),
            req.tenantId(),
            req.connectionId(),
            req.toolName(),
            req.argumentsHash(),
            req.argumentsJson(),
            req.riskLevel(),
            req.requestedBy(),
            rejectedBy != null ? rejectedBy : "operator",
            "REJECTED",
            req.expiresAt(),
            null,
            req.createdAt()
        );

        if (jdbcTemplate != null) {
            try {
                jdbcTemplate.update("""
                    UPDATE mcp_approval_requests
                       SET status = 'REJECTED', approved_by = ?, updated_at = NOW()
                     WHERE tenant_id = ? AND id = ?
                    """,
                    rejected.approvedBy(),
                    tenantId,
                    requestId
                );
            } catch (Exception ex) {
                log.error("Failed rejecting request in DB: {}", ex.getMessage());
                throw new IllegalStateException("Falha ao registrar rejeição no banco: " + ex.getMessage(), ex);
            }
        } else {
            inMemoryTenantApprovals.get(tenantId).put(requestId, rejected);
        }

        return rejected;
    }

    public List<McpApprovalRequestRecord> listApprovalRequests(UUID tenantId, UUID connectionId) {
        requireConnectionOwnership(tenantId, connectionId);

        if (jdbcTemplate != null) {
            try {
                return jdbcTemplate.query("""
                    SELECT id, tenant_id, connection_id, tool_name, arguments_hash,
                           arguments_json, risk_level, requested_by, approved_by,
                           status, expires_at, consumed_at, created_at
                      FROM mcp_approval_requests
                     WHERE tenant_id = ? AND connection_id = ?
                     ORDER BY created_at DESC
                     LIMIT 50
                    """,
                    (rs, idx) -> new McpApprovalRequestRecord(
                        rs.getObject("id", UUID.class),
                        rs.getObject("tenant_id", UUID.class),
                        rs.getObject("connection_id", UUID.class),
                        rs.getString("tool_name"),
                        rs.getString("arguments_hash"),
                        rs.getString("arguments_json"),
                        rs.getString("risk_level"),
                        rs.getString("requested_by"),
                        rs.getString("approved_by"),
                        rs.getString("status"),
                        rs.getTimestamp("expires_at").toInstant(),
                        rs.getTimestamp("consumed_at") != null ? rs.getTimestamp("consumed_at").toInstant() : null,
                        rs.getTimestamp("created_at").toInstant()
                    ),
                    tenantId,
                    connectionId
                );
            } catch (Exception ex) {
                log.error("Failed listing approvals from DB: {}", ex.getMessage());
                throw new IllegalStateException("Erro ao listar aprovações no banco: " + ex.getMessage(), ex);
            }
        }

        Map<UUID, McpApprovalRequestRecord> map = inMemoryTenantApprovals.get(tenantId);
        if (map == null) return Collections.emptyList();
        return map.values().stream()
            .filter(r -> r.connectionId().equals(connectionId))
            .sorted((a, b) -> b.createdAt().compareTo(a.createdAt()))
            .toList();
    }

    public List<McpToolExecutionLogRecord> listExecutionLogs(UUID tenantId, UUID connectionId) {
        requireConnectionOwnership(tenantId, connectionId);

        if (jdbcTemplate != null) {
            try {
                return jdbcTemplate.query("""
                    SELECT id, tenant_id, connection_id, tool_name, approval_request_id,
                           executed_by, arguments_hash, execution_status, output_summary,
                           error_message, duration_ms, created_at
                      FROM mcp_tool_execution_logs
                     WHERE tenant_id = ? AND connection_id = ?
                     ORDER BY created_at DESC
                     LIMIT 100
                    """,
                    (rs, idx) -> new McpToolExecutionLogRecord(
                        rs.getObject("id", UUID.class),
                        rs.getObject("tenant_id", UUID.class),
                        rs.getObject("connection_id", UUID.class),
                        rs.getString("tool_name"),
                        rs.getObject("approval_request_id", UUID.class),
                        rs.getString("executed_by"),
                        rs.getString("arguments_hash"),
                        rs.getString("execution_status"),
                        rs.getString("output_summary"),
                        rs.getString("error_message"),
                        rs.getLong("duration_ms"),
                        rs.getTimestamp("created_at").toInstant()
                    ),
                    tenantId,
                    connectionId
                );
            } catch (Exception ex) {
                log.error("Failed listing logs from DB: {}", ex.getMessage());
                throw new IllegalStateException("Erro ao listar logs no banco: " + ex.getMessage(), ex);
            }
        }

        List<McpToolExecutionLogRecord> list = inMemoryTenantExecutionLogs.get(tenantId);
        if (list == null) return Collections.emptyList();
        return list.stream()
            .filter(l -> l.connectionId().equals(connectionId))
            .sorted((a, b) -> b.createdAt().compareTo(a.createdAt()))
            .toList();
    }

    private void recordExecutionLog(McpToolExecutionLogRecord logRecord) {
        if (jdbcTemplate != null) {
            try {
                jdbcTemplate.update("""
                    INSERT INTO mcp_tool_execution_logs (
                        id, tenant_id, connection_id, tool_name, approval_request_id,
                        executed_by, arguments_hash, execution_status, output_summary,
                        error_message, duration_ms, created_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    logRecord.id(),
                    logRecord.tenantId(),
                    logRecord.connectionId(),
                    logRecord.toolName(),
                    logRecord.approvalRequestId(),
                    logRecord.executedBy(),
                    logRecord.argumentsHash(),
                    logRecord.executionStatus(),
                    logRecord.outputSummary(),
                    logRecord.errorMessage(),
                    logRecord.durationMs(),
                    Timestamp.from(logRecord.createdAt())
                );
            } catch (Exception ex) {
                log.warn("Non-fatal: could not persist execution log to DB: {}", ex.getMessage());
            }
        } else {
            inMemoryTenantExecutionLogs
                .computeIfAbsent(logRecord.tenantId(), k -> new ArrayList<>())
                .add(logRecord);
        }
    }

    private void consumeApprovalRequest(UUID tenantId, UUID requestId) {
        Instant now = Instant.now();
        if (jdbcTemplate != null) {
            try {
                jdbcTemplate.update("""
                    UPDATE mcp_approval_requests
                       SET status = 'CONSUMED', consumed_at = ?
                     WHERE tenant_id = ? AND id = ?
                    """,
                    Timestamp.from(now),
                    tenantId,
                    requestId
                );
            } catch (Exception ex) {
                log.error("Failed consuming approval request in DB: {}", ex.getMessage());
                throw new IllegalStateException("Falha ao consumir solicitação de aprovação: " + ex.getMessage(), ex);
            }
        } else {
            McpApprovalRequestRecord prior = inMemoryTenantApprovals.get(tenantId).get(requestId);
            if (prior != null) {
                inMemoryTenantApprovals.get(tenantId).put(requestId, new McpApprovalRequestRecord(
                    prior.id(), prior.tenantId(), prior.connectionId(), prior.toolName(),
                    prior.argumentsHash(), prior.argumentsJson(), prior.riskLevel(),
                    prior.requestedBy(), prior.approvedBy(), "CONSUMED",
                    prior.expiresAt(), now, prior.createdAt()
                ));
            }
        }
    }

    /**
     * Executes an MCP tool through the protocol client after enforcing strict approval gates.
     */
    public McpProtocolClient.McpToolCallResult callTool(
        UUID tenantId,
        UUID connectionId,
        String toolName,
        Map<String, Object> arguments,
        UUID approvalRequestId,
        String executedBy
    ) {
        McpServerConnectionRecord conn = requireConnectionOwnership(tenantId, connectionId);

        McpDiscoveredToolRecord tool = listTools(tenantId, connectionId).stream()
            .filter(t -> t.toolName().equalsIgnoreCase(toolName))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ferramenta '" + toolName + "' não encontrada nesta conexão."));

        if (!tool.enabled()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "A ferramenta '" + toolName + "' está desativada pelo operador.");
        }

        if (permissionService.isReadOnlyMode(conn.id()) && tool.riskLevel() != McpToolRiskLevel.READ) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "O servidor MCP está configurado em modo estrito 'Somente Leitura'. Operações mutantes são proibidas.");
        }

        boolean requiresApproval = tool.requiresHumanApproval() || tool.riskLevel() != McpToolRiskLevel.READ;
        String argsHash = computeArgumentsHash(arguments);

        if (requiresApproval) {
            if (approvalRequestId == null) {
                // Generate a pending approval request and fail-closed with HTTP 428 Precondition Required
                McpApprovalRequestRecord pendingReq = createApprovalRequest(
                    tenantId, connectionId, tool.toolName(), arguments, executedBy != null ? executedBy : "system"
                );
                throw new McpApprovalRequiredException(pendingReq);
            }

            // Verify approval request
            McpApprovalRequestRecord approval = findApprovalRequest(tenantId, approvalRequestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Solicitação de aprovação inexistente."));

            if (!approval.connectionId().equals(connectionId) || !approval.toolName().equalsIgnoreCase(toolName)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "A solicitação de aprovação não corresponde a esta ferramenta.");
            }
            if (!"APPROVED".equalsIgnoreCase(approval.status())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "A solicitação de aprovação não está autorizada (status: " + approval.status() + ").");
            }
            if (approval.expiresAt().isBefore(Instant.now())) {
                throw new ResponseStatusException(HttpStatus.GONE, "A solicitação de aprovação expirou.");
            }
            if (!argsHash.equals(approval.argumentsHash())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Os argumentos fornecidos divergem do conteúdo explicitamente autorizado (hash mismatch).");
            }

            // Single use: mark consumed immediately
            consumeApprovalRequest(tenantId, approvalRequestId);
        }

        String token = null;
        if (credentialVault != null) {
            token = credentialVault.resolveSecret("MCP_TOKEN_" + connectionId.toString()).orElse(null);
        }

        long startTime = System.currentTimeMillis();
        try {
            McpProtocolClient.McpToolCallResult result = protocolClient.callTool(conn.serverUrl(), token, toolName, arguments, Duration.ofSeconds(15));
            long duration = System.currentTimeMillis() - startTime;

            recordExecutionLog(new McpToolExecutionLogRecord(
                UUID.randomUUID(),
                tenantId,
                connectionId,
                toolName,
                approvalRequestId,
                executedBy != null ? executedBy : "operator",
                argsHash,
                "SUCCESS",
                result.rawOutput(),
                null,
                duration,
                Instant.now()
            ));

            return result;
        } catch (Exception ex) {
            long duration = System.currentTimeMillis() - startTime;
            recordExecutionLog(new McpToolExecutionLogRecord(
                UUID.randomUUID(),
                tenantId,
                connectionId,
                toolName,
                approvalRequestId,
                executedBy != null ? executedBy : "operator",
                argsHash,
                "FAILED",
                null,
                ex.getMessage(),
                duration,
                Instant.now()
            ));
            throw ex;
        }
    }

    /**
     * Backward-compatible callTool signature. Auto-provisions and approves a single-use token
     * if humanApprovalProvided is true, or triggers the approval requirement exception if false.
     */
    public McpProtocolClient.McpToolCallResult callTool(
        UUID tenantId,
        UUID connectionId,
        String toolName,
        Map<String, Object> arguments,
        boolean humanApprovalProvided
    ) {
        if (!humanApprovalProvided) {
            return callTool(tenantId, connectionId, toolName, arguments, (UUID) null, "legacy-caller");
        }
        // Human approval explicitly claimed: create and approve request immediately to satisfy single-use tracking
        McpApprovalRequestRecord req = createApprovalRequest(tenantId, connectionId, toolName, arguments, "caller-with-approval");
        approveRequest(tenantId, req.id(), "operator-explicit-approval");
        return callTool(tenantId, connectionId, toolName, arguments, req.id(), "caller-with-approval");
    }

    public boolean disconnect(UUID tenantId, UUID connectionId) {
        McpServerConnectionRecord conn = requireConnectionOwnership(tenantId, connectionId);

        oauthService.purgeConnectionTokens(connectionId);
        Instant now = Instant.now();
        McpServerConnectionRecord updated = new McpServerConnectionRecord(
            conn.id(),
            conn.tenantId(),
            conn.name(),
            conn.serverUrl(),
            conn.transportType(),
            conn.authType(),
            McpConnectionStatus.DISCONNECTED,
            "REVOKED",
            conn.protocolVersion(),
            conn.discoveredToolsCount(),
            conn.discoveredResourcesCount(),
            conn.lastConnectedAt(),
            "Conexão desconectada e credenciais revogadas pelo operador.",
            conn.createdAt(),
            now.toString()
        );

        saveConnectionRecord(updated);
        return true;
    }

    public boolean removeConnection(UUID tenantId, UUID connectionId) {
        requireConnectionOwnership(tenantId, connectionId);

        disconnect(tenantId, connectionId);
        toolRegistry.removeTools(tenantId, connectionId);

        if (jdbcTemplate != null) {
            try {
                jdbcTemplate.update("""
                    DELETE FROM mcp_connections
                     WHERE tenant_id = ? AND id = ?
                    """,
                    tenantId,
                    connectionId
                );
            } catch (Exception ex) {
                log.error("Database delete failed: {}", ex.getMessage());
                throw new IllegalStateException("Falha ao excluir conexão do banco: " + ex.getMessage(), ex);
            }
        }

        Map<UUID, McpServerConnectionRecord> tenantMap = inMemoryTenantConnections.get(tenantId);
        if (tenantMap != null) {
            tenantMap.remove(connectionId);
        }
        return true;
    }

    private void saveConnectionRecord(McpServerConnectionRecord record) {
        if (record == null || record.tenantId() == null) return;

        if (jdbcTemplate != null) {
            try {
                jdbcTemplate.update("""
                    INSERT INTO mcp_connections (
                        id, tenant_id, name, server_url, transport_type, auth_type,
                        connection_status, auth_status, protocol_version, discovered_tools_count,
                        discovered_resources_count, last_connected_at, last_error_message,
                        created_at, updated_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
                    ON CONFLICT (id) DO UPDATE SET
                        name = EXCLUDED.name,
                        server_url = EXCLUDED.server_url,
                        transport_type = EXCLUDED.transport_type,
                        auth_type = EXCLUDED.auth_type,
                        connection_status = EXCLUDED.connection_status,
                        auth_status = EXCLUDED.auth_status,
                        protocol_version = EXCLUDED.protocol_version,
                        discovered_tools_count = EXCLUDED.discovered_tools_count,
                        discovered_resources_count = EXCLUDED.discovered_resources_count,
                        last_connected_at = EXCLUDED.last_connected_at,
                        last_error_message = EXCLUDED.last_error_message,
                        updated_at = NOW()
                    """,
                    record.id(),
                    record.tenantId(),
                    record.name(),
                    record.serverUrl(),
                    record.transportType().name(),
                    record.authType().name(),
                    record.connectionStatus().name(),
                    record.authStatus(),
                    record.protocolVersion(),
                    record.discoveredToolsCount(),
                    record.discoveredResourcesCount(),
                    record.lastConnectedAt() != null ? Timestamp.from(Instant.parse(record.lastConnectedAt())) : null,
                    record.lastErrorMessage()
                );
            } catch (Exception ex) {
                log.error("Failed persisting connection to DB: {}", ex.getMessage());
                throw new IllegalStateException("Falha ao salvar conexão no banco de dados: " + ex.getMessage(), ex);
            }
            return;
        }

        inMemoryTenantConnections
            .computeIfAbsent(record.tenantId(), k -> new ConcurrentHashMap<>())
            .put(record.id(), record);
    }

    private void saveToolsRecords(UUID tenantId, UUID connectionId, List<McpDiscoveredToolRecord> tools) {
        if (tools == null || tools.isEmpty() || tenantId == null) {
            return;
        }

        if (jdbcTemplate != null) {
            try {
                for (McpDiscoveredToolRecord t : tools) {
                    String schemaStr = objectMapper.writeValueAsString(t.inputSchema() != null ? t.inputSchema() : Map.of("type", "object"));
                    jdbcTemplate.update("""
                        INSERT INTO mcp_discovered_tools (
                            id, connection_id, tenant_id, tool_name, description,
                            risk_level, enabled, requires_human_approval, input_schema_json,
                            created_at, updated_at
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
                        ON CONFLICT (connection_id, tool_name) DO UPDATE SET
                            description = EXCLUDED.description,
                            risk_level = EXCLUDED.risk_level,
                            input_schema_json = EXCLUDED.input_schema_json,
                            updated_at = NOW()
                        """,
                        UUID.randomUUID(),
                        connectionId,
                        tenantId,
                        t.toolName(),
                        t.description(),
                        t.riskLevel().name(),
                        t.enabled(),
                        t.requiresHumanApproval(),
                        schemaStr
                    );
                }
            } catch (Exception ex) {
                log.error("Failed persisting discovered tools to DB: {}", ex.getMessage());
                throw new IllegalStateException("Falha ao salvar ferramentas no banco de dados: " + ex.getMessage(), ex);
            }
        }
    }
}
