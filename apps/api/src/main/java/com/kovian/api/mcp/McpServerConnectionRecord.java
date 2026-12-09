package com.kovian.api.mcp;

import java.time.Instant;
import java.util.UUID;

public record McpServerConnectionRecord(
    UUID id,
    UUID tenantId,
    String name,
    String serverUrl,
    McpTransportType transportType,
    McpAuthType authType,
    McpConnectionStatus connectionStatus,
    String authStatus,
    String protocolVersion,
    int discoveredToolsCount,
    int discoveredResourcesCount,
    String lastConnectedAt,
    String lastErrorMessage,
    String createdAt,
    String updatedAt
) {}
