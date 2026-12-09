package com.dev.quikkkk.modules.workout.dto.response;

import com.dev.quikkkk.modules.workout.enums.ProgressionStrategy;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class WorkoutProgressionRuleResponse {
    private String id;
    private String workoutPlanExerciseId;
    private Integer weekNumber;
    private BigDecimal targetLoadKg;
    private Integer minReps;
    private Integer maxReps;
    private BigDecimal targetRpe;
    private Integer targetRir;
    private BigDecimal progressionValue;
    private ProgressionStrategy progressionStrategy;
    private String notes;
}
