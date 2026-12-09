package com.kovian.api.mcp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Registry holding discovered tools across all registered MCP servers.
 * Strictly partitioned by tenantId to enforce complete multi-tenant isolation.
 */
@Component
public class McpToolRegistry {

    // tenantId -> (connectionId -> List of tools)
    private final Map<UUID, Map<UUID, List<McpDiscoveredToolRecord>>> toolsByTenantAndConnection = new ConcurrentHashMap<>();

    public void registerTools(UUID tenantId, UUID connectionId, List<McpDiscoveredToolRecord> tools) {
        if (tenantId == null || connectionId == null || tools == null) {
            return;
        }
        toolsByTenantAndConnection
            .computeIfAbsent(tenantId, k -> new ConcurrentHashMap<>())
            .put(connectionId, new ArrayList<>(tools));
    }

    public List<McpDiscoveredToolRecord> listTools(UUID tenantId, UUID connectionId) {
        if (tenantId == null || connectionId == null) {
            return Collections.emptyList();
        }
        Map<UUID, List<McpDiscoveredToolRecord>> tenantMap = toolsByTenantAndConnection.get(tenantId);
        if (tenantMap == null) {
            return Collections.emptyList();
        }
        return tenantMap.getOrDefault(connectionId, Collections.emptyList());
    }

    public List<McpDiscoveredToolRecord> listAllEnabledTools(UUID tenantId) {
        if (tenantId == null) {
            return Collections.emptyList();
        }
        Map<UUID, List<McpDiscoveredToolRecord>> tenantMap = toolsByTenantAndConnection.get(tenantId);
        if (tenantMap == null) {
            return Collections.emptyList();
        }
        List<McpDiscoveredToolRecord> result = new ArrayList<>();
        for (List<McpDiscoveredToolRecord> list : tenantMap.values()) {
            for (McpDiscoveredToolRecord tool : list) {
                if (tool.enabled()) {
                    result.add(tool);
                }
            }
        }
        return result;
    }

    public Optional<McpDiscoveredToolRecord> findTool(UUID tenantId, UUID connectionId, String toolName) {
        if (tenantId == null || connectionId == null || toolName == null) {
            return Optional.empty();
        }
        return listTools(tenantId, connectionId).stream()
            .filter(t -> t.toolName().equalsIgnoreCase(toolName.trim()))
            .findFirst();
    }

    public boolean updateToolStatus(UUID tenantId, UUID connectionId, String toolName, boolean enabled, boolean requiresHumanApproval) {
        if (tenantId == null || connectionId == null || toolName == null) {
            return false;
        }
        Map<UUID, List<McpDiscoveredToolRecord>> tenantMap = toolsByTenantAndConnection.get(tenantId);
        if (tenantMap == null) {
            return false;
        }
        List<McpDiscoveredToolRecord> list = tenantMap.get(connectionId);
        if (list == null) {
            return false;
        }
        for (int i = 0; i < list.size(); i++) {
            McpDiscoveredToolRecord current = list.get(i);
            if (current.toolName().equalsIgnoreCase(toolName.trim())) {
                McpDiscoveredToolRecord updated = new McpDiscoveredToolRecord(
                    current.id(),
                    current.connectionId(),
                    current.toolName(),
                    current.description(),
                    current.inputSchema(),
                    current.riskLevel(),
                    enabled,
                    requiresHumanApproval,
                    current.createdAt()
                );
                list.set(i, updated);
                return true;
            }
        }
        return false;
    }

    public void removeTools(UUID tenantId, UUID connectionId) {
        if (tenantId != null && connectionId != null) {
            Map<UUID, List<McpDiscoveredToolRecord>> tenantMap = toolsByTenantAndConnection.get(tenantId);
            if (tenantMap != null) {
                tenantMap.remove(connectionId);
            }
        }
    }
}
