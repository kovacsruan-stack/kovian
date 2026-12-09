package com.dev.quikkkk.modules.workout.dto.response;

import com.dev.quikkkk.modules.workout.enums.ProgressionStrategy;
import com.dev.quikkkk.modules.workout.enums.TrainingTechnique;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

@Getter @Setter @Builder @AllArgsConstructor @NoArgsConstructor
public class WorkoutPlanExerciseResponse {
    private String id;
    private ExerciseShortResponse exercise;
    private String structureNodeId;
    private Integer dayNumber;
    private Integer orderIndex;
    private Integer sets;
    private Integer reps;
    private Integer minReps;
    private Integer maxReps;
    private Integer durationSeconds;
    private Integer restSeconds;
    private BigDecimal targetLoadKg;
    private BigDecimal targetRpe;
    private Integer targetRir;
    private BigDecimal progressionValue;
    private ProgressionStrategy progressionStrategy;
    private String tempo;
    private TrainingTechnique technique;
    private String notes;
}
