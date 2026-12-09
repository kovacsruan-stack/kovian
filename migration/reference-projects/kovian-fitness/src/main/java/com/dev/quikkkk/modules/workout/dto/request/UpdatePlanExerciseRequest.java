package com.dev.quikkkk.modules.workout.dto.request;

import com.dev.quikkkk.modules.workout.enums.ProgressionStrategy;
import com.dev.quikkkk.modules.workout.enums.TrainingTechnique;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

@AllArgsConstructor @NoArgsConstructor @Builder @Getter @Setter
public class UpdatePlanExerciseRequest {
    @Min(value = 1, message = "VALIDATION.EXERCISE.SETS.MIN") private Integer sets;
    @Min(value = 1, message = "VALIDATION.EXERCISE.REPS.MIN") private Integer reps;
    @Min(value = 1, message = "VALIDATION.EXERCISE.REPS.MIN") private Integer minReps;
    @Min(value = 1, message = "VALIDATION.EXERCISE.REPS.MIN") private Integer maxReps;
    @Min(value = 0, message = "VALIDATION.EXERCISE.DURATION.MIN") private Integer durationSeconds;
    @Min(value = 0, message = "VALIDATION.EXERCISE.REST.MIN") private Integer restSeconds;
    @DecimalMin(value = "0.0", message = "VALIDATION.EXERCISE.LOAD.MIN") @DecimalMax(value = "999999.99", message = "VALIDATION.EXERCISE.LOAD.MAX") private BigDecimal targetLoadKg;
    @DecimalMin(value = "0.0", message = "VALIDATION.EXERCISE.RPE.MIN") @DecimalMax(value = "10.0", message = "VALIDATION.EXERCISE.RPE.MAX") private BigDecimal targetRpe;
    @Min(value = 0, message = "VALIDATION.EXERCISE.RIR.MIN") private Integer targetRir;
    @DecimalMin(value = "0.0", message = "VALIDATION.EXERCISE.PROGRESSION.MIN") private BigDecimal progressionValue;
    private ProgressionStrategy progressionStrategy;
    @Size(max = 20, message = "VALIDATION.EXERCISE.TEMPO.MAX") private String tempo;
    private TrainingTechnique technique;
    private String notes;
}
