package com.dev.quikkkk.modules.workout.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class LogWorkoutRequest {
    @NotBlank(message = "VALIDATION.WORKOUT_LOG.EXERCISE_ID.NOT_BLANK")
    private String exerciseId;

    private String workoutPlanExerciseId;

    private String executionSessionId;

    @NotBlank(message = "VALIDATION.WORKOUT_LOG.CLIENT_WROKOUT_PLAN_ID.NOT_BLANK")
    private String clientWorkoutPlanId;

    @Min(value = 1, message = "VALIDATION.WORKOUT_LOG.SETS.MIN")
    private Integer setsCompleted;

    @Min(value = 1, message = "VALIDATION.WORKOUT_LOG.REPS.MIN")
    private Integer repsCompleted;

    @PositiveOrZero(message = "VALIDATION.WORKOUT_LOG.WEIGHT.POSITIVE")
    private Double weightUsed;

    @PositiveOrZero(message = "VALIDATION.WORKOUT_LOG.DURATION.POSITIVE")
    private Integer durationSeconds;

    @Min(value = 1, message = "VALIDATION.WORKOUT_LOG.DIFFICULTY.MIN")
    @Max(value = 5, message = "VALIDATION.WORKOUT_LOG.DIFFICULTY.MAX")
    private Integer difficultRating;

    private String notes;

    @Valid
    private List<CreateWorkoutLogSetRequest> sets;

    @Valid
    private MovementEvidenceRequest movementEvidence;
}
