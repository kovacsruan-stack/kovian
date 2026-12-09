package com.dev.quikkkk.modules.workout.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class CreateWorkoutLogSetRequest {
    @Min(value = 1, message = "VALIDATION.WORKOUT_LOG_SET.NUMBER.MIN")
    private Integer setNumber;

    @Min(value = 1, message = "VALIDATION.WORKOUT_LOG_SET.REPS.MIN")
    private Integer repsCompleted;

    @DecimalMin(value = "0.0", message = "VALIDATION.WORKOUT_LOG_SET.WEIGHT.MIN")
    @DecimalMax(value = "999999.99", message = "VALIDATION.WORKOUT_LOG_SET.WEIGHT.MAX")
    private BigDecimal weightUsed;

    @Min(value = 0, message = "VALIDATION.WORKOUT_LOG_SET.DURATION.MIN")
    private Integer durationSeconds;

    @DecimalMin(value = "0.0", message = "VALIDATION.WORKOUT_LOG_SET.RPE.MIN")
    @DecimalMax(value = "10.0", message = "VALIDATION.WORKOUT_LOG_SET.RPE.MAX")
    private BigDecimal rpe;

    @Min(value = 0, message = "VALIDATION.WORKOUT_LOG_SET.RIR.MIN")
    private Integer rir;

    @Size(max = 2000, message = "VALIDATION.WORKOUT_LOG_SET.NOTES.MAX")
    private String notes;
}
