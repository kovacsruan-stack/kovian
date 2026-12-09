package com.dev.quikkkk.modules.workout.dto.request;

import com.dev.quikkkk.modules.workout.enums.ProgressionStrategy;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class UpsertWorkoutProgressionRuleRequest {
    @NotNull
    @Min(1)
    private Integer weekNumber;

    @DecimalMin(value = "0.0", inclusive = true)
    private BigDecimal targetLoadKg;

    @Min(1)
    private Integer minReps;

    @Min(1)
    private Integer maxReps;

    @DecimalMin(value = "0.0", inclusive = true)
    @Max(10)
    private BigDecimal targetRpe;

    @Min(0)
    private Integer targetRir;

    @DecimalMin(value = "0.0", inclusive = true)
    private BigDecimal progressionValue;

    @NotNull
    private ProgressionStrategy progressionStrategy = ProgressionStrategy.NONE;

    @Size(max = 5000)
    private String notes;
}
