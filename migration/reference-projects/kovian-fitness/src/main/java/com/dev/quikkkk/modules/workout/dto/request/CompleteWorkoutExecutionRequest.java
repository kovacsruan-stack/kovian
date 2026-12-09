package com.dev.quikkkk.modules.workout.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CompleteWorkoutExecutionRequest {
    @Min(0)
    private Integer elapsedSeconds;
    @Min(1)
    @Max(5)
    private Integer feedbackRating;
    @Size(max = 4000)
    private String feedbackNote;
}
