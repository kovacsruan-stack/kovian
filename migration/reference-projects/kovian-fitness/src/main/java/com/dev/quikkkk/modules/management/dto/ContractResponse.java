package com.dev.quikkkk.modules.management.dto;

import java.time.LocalDateTime;

public record ContractResponse(
        String id,
        String title,
        String content,
        String version,
        boolean active,
        String clientId,
        String membershipId,
        LocalDateTime acceptedAt,
        String acceptedByUserId
) {}
