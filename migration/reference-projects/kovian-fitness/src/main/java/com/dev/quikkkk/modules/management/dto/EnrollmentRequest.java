package com.dev.quikkkk.modules.management.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

public record EnrollmentRequest(@NotBlank String clientId, @NotBlank String planId, LocalDate startDate, LocalDate endDate) {}
