package com.dev.quikkkk.modules.workout.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class StartWorkoutExecutionRequest {
    @NotBlank
    private String assignmentId;
    @Min(1)
    private Integer weekNumber;
    @Min(1)
    private Integer sessionNumber;
}
