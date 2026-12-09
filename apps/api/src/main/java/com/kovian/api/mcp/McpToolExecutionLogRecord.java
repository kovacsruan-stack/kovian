package com.kovian.api.mcp;

import java.time.Instant;
import java.util.UUID;

public record McpToolExecutionLogRecord(
    UUID id,
    UUID tenantId,
    UUID connectionId,
    String toolName,
    UUID approvalRequestId,
    String executedBy,
    String argumentsHash,
    String executionStatus,
    String outputSummary,
    String errorMessage,
    long durationMs,
    Instant createdAt
) {}
