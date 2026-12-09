package com.dev.quikkkk.modules.workout.dto.response;

import com.dev.quikkkk.modules.workout.enums.ProgressionStrategy;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * Effective prescription for a specific program week.
 * The base prescription remains immutable; weekly progression is exposed as an overlay.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EffectiveWorkoutPlanExerciseResponse {
    private WorkoutPlanExerciseResponse basePrescription;
    private Integer weekNumber;
    private boolean progressionApplied;
    private String progressionRuleId;
    private Integer effectiveSets;
    private Integer effectiveReps;
    private Integer effectiveMinReps;
    private Integer effectiveMaxReps;
    private Integer effectiveDurationSeconds;
    private Integer effectiveRestSeconds;
    private BigDecimal effectiveTargetLoadKg;
    private BigDecimal effectiveTargetRpe;
    private Integer effectiveTargetRir;
    private BigDecimal effectiveProgressionValue;
    private ProgressionStrategy effectiveProgressionStrategy;
    private String effectiveNotes;
    @Builder.Default
    private List<ExerciseMediaResponse> media = List.of();
}
