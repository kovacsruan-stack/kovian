package com.kovian.api.mcp;

import java.time.Instant;
import java.util.UUID;

public record McpApprovalRequestRecord(
    UUID id,
    UUID tenantId,
    UUID connectionId,
    String toolName,
    String argumentsHash,
    String argumentsJson,
    String riskLevel,
    String requestedBy,
    String approvedBy,
    String status,
    Instant expiresAt,
    Instant consumedAt,
    Instant createdAt
) {}
