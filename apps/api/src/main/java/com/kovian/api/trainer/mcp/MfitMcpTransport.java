package com.kovian.api.trainer.mcp;

import java.util.Map;

/**
 * Pluggable transport interface for MFIT Personal MCP communication.
 */
public interface MfitMcpTransport {

    record McpRequest(
        MfitMcpOperation operation,
        Map<String, Object> parameters,
        String idempotencyKey
    ) {}

    record McpResponse(
        String status,
        boolean success,
        Map<String, Object> data,
        String errorMessage,
        int retryAfterSeconds
    ) {}

    McpResponse execute(McpRequest request);

    String transportStatus();
}
