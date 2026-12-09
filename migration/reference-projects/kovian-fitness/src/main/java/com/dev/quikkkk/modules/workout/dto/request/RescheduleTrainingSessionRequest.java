package com.dev.quikkkk.modules.workout.dto.request;
import jakarta.validation.constraints.NotBlank;
public record RescheduleTrainingSessionRequest(@NotBlank String targetSessionId) {}