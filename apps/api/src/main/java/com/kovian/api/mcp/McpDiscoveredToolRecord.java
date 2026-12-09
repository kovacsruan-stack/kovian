package com.kovian.api.mcp;

import java.util.Map;
import java.util.UUID;

public record McpDiscoveredToolRecord(
    UUID id,
    UUID connectionId,
    String toolName,
    String description,
    Map<String, Object> inputSchema,
    McpToolRiskLevel riskLevel,
    boolean enabled,
    boolean requiresHumanApproval,
    String createdAt
) {}
