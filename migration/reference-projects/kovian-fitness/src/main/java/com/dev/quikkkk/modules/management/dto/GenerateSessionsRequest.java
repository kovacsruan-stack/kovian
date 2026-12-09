package com.dev.quikkkk.modules.management.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record GenerateSessionsRequest(
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @Min(1) @Max(180) int maxDays
) {}
