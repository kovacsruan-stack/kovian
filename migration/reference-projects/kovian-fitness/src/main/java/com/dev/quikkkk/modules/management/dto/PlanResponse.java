package com.dev.quikkkk.modules.management.dto;

import com.dev.quikkkk.modules.membership.enums.MembershipType;

import java.math.BigDecimal;

public record PlanResponse(
        String id,
        String name,
        String description,
        MembershipType membershipType,
        BigDecimal price,
        Integer durationMonths,
        Integer visitLimit,
        Integer sessionsPerWeek,
        String modality,
        String contractTemplateId,
        boolean replacementEnabled,
        Integer replacementCredits,
        Integer replacementValidityDays,
        Integer cancellationWindowHours,
        String salesStatus,
        String marketRegion,
        boolean active,
        String trainerId
) {}
