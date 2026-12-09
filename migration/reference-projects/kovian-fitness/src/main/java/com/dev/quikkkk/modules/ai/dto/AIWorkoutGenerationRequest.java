package com.dev.quikkkk.modules.ai.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record AIWorkoutGenerationRequest(
        @Size(max = 100) String clientId,
        @jakarta.validation.constraints.NotBlank @Size(max = 500) String goal,
        @jakarta.validation.constraints.NotBlank @Size(max = 40) String level,
        @Min(1) @Max(7) int sessionsPerWeek,
        @Min(1) @Max(52) int durationWeeks,
        @Size(max = 1000) String equipment,
        @Size(max = 2000) String constraints,
        @Size(max = 1000) String preferences) {
}
