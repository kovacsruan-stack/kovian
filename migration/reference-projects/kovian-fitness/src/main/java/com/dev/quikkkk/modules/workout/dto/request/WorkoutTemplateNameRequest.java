package com.dev.quikkkk.modules.workout.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WorkoutTemplateNameRequest(
        @NotBlank(message = "Template name is required")
        @Size(max = 200, message = "Template name must have at most 200 characters")
        String name
) {}
