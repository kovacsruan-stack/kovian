package com.dev.quikkkk.modules.workout.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProgressionAnalysisRequest {
    @NotBlank(message = "VALIDATION.PROGRESSION.PLAN_EXERCISE_REQUIRED")
    private String workoutPlanExerciseId;

    @NotBlank(message = "VALIDATION.PROGRESSION.ASSIGNMENT_REQUIRED")
    private String assignmentId;

    @Positive(message = "VALIDATION.PROGRESSION.SESSIONS_LIMIT.POSITIVE")
    private Integer sessionsLimit = 5;
}
