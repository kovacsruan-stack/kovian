package com.kovian.api.mcp;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Enforces permission policies, read-only modes, and human approval gates for MCP tool executions.
 */
@Service
public class McpPermissionService {

    private static final Logger log = LoggerFactory.getLogger(McpPermissionService.class);

    private final JdbcTemplate jdbcTemplate;
    // connectionId -> readOnlyMode
    private final Map<UUID, Boolean> readOnlyModes = new ConcurrentHashMap<>();

    public McpPermissionService() {
        this(null);
    }

    @Autowired
    public McpPermissionService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public record ExecutionAuthorizationResult(
        boolean authorized,
        boolean requiresHumanApproval,
        String rejectionReason
    ) {}

    public void setReadOnlyMode(UUID connectionId, boolean readOnly) {
        if (connectionId == null) return;
        readOnlyModes.put(connectionId, readOnly);
        if (jdbcTemplate != null) {
            try {
                jdbcTemplate.update("""
                    UPDATE mcp_connections
                       SET read_only_mode = ?, updated_at = NOW()
                     WHERE id = ?
                    """,
                    readOnly,
                    connectionId
                );
            } catch (Exception ex) {
                log.error("Failed persisting read_only_mode to database for connection {}: {}", connectionId, ex.getMessage());
                throw new IllegalStateException("Falha ao persistir modo somente leitura no banco de dados: " + ex.getMessage(), ex);
            }
        }
    }

    public boolean isReadOnlyMode(UUID connectionId) {
        if (connectionId == null) return false;
        if (jdbcTemplate != null) {
            try {
                Boolean dbMode = jdbcTemplate.queryForObject(
                    "SELECT read_only_mode FROM mcp_connections WHERE id = ?",
                    Boolean.class,
                    connectionId
                );
                if (dbMode != null) {
                    readOnlyModes.put(connectionId, dbMode);
                    return dbMode;
                }
            } catch (Exception ex) {
                // fall through to cached/memory
            }
        }
        return readOnlyModes.getOrDefault(connectionId, false);
    }

    public ExecutionAuthorizationResult evaluateToolExecution(
        McpServerConnectionRecord connection,
        McpDiscoveredToolRecord tool,
        boolean hasValidApproval
    ) {
        if (tool == null) {
            return new ExecutionAuthorizationResult(false, false, "Ferramenta não registrada. Negação por padrão.");
        }

        if (!tool.enabled()) {
            return new ExecutionAuthorizationResult(false, false, "A ferramenta '" + tool.toolName() + "' está desativada pelo operador.");
        }

        if (isReadOnlyMode(connection.id()) && tool.riskLevel() != McpToolRiskLevel.READ) {
            return new ExecutionAuthorizationResult(false, false, "O servidor MCP está configurado em modo estrito 'Somente Leitura'. Operações mutantes são proibidas.");
        }

        if (tool.requiresHumanApproval() || tool.riskLevel().defaultRequireApproval()) {
            if (!hasValidApproval) {
                return new ExecutionAuthorizationResult(
                    false,
                    true,
                    "A ferramenta '" + tool.toolName() + "' possui nível de risco " + tool.riskLevel() + " e exige solicitação de aprovação humana explícita prévia."
                );
            }
        }

        return new ExecutionAuthorizationResult(true, false, null);
    }
}
