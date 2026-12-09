package com.dev.quikkkk.modules.management.dto;

import com.dev.quikkkk.modules.membership.enums.MembershipType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record CreatePlanRequest(
        @NotBlank String name,
        String description,
        @NotNull MembershipType membershipType,
        @NotNull @Positive BigDecimal price,
        Integer visitLimit,
        @Positive Integer sessionsPerWeek,
        String modality,
        String contractTemplateId,
        String trainerId,
        Boolean replacementEnabled,
        @PositiveOrZero Integer replacementCredits,
        Integer replacementValidityDays,
        @Min(0) @Max(168) Integer cancellationWindowHours,
        String salesStatus,
        String marketRegion
) {
    public CreatePlanRequest {
        replacementEnabled = replacementEnabled == null ? Boolean.FALSE : replacementEnabled;
        replacementCredits = replacementCredits == null ? 0 : replacementCredits;
        replacementValidityDays = replacementValidityDays == null ? 30 : replacementValidityDays;
        cancellationWindowHours = cancellationWindowHours == null ? 12 : cancellationWindowHours;
        salesStatus = salesStatus == null || salesStatus.isBlank() ? "AVAILABLE" : salesStatus;
        marketRegion = marketRegion == null || marketRegion.isBlank() ? "BRAZIL" : marketRegion;
    }
}
