package com.dev.quikkkk.modules.workout.dto.request;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WorkoutExecutionHeartbeatRequest {
    @Min(0)
    private Integer elapsedSeconds;
}
