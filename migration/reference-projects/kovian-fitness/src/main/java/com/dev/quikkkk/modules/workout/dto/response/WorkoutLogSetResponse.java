package com.dev.quikkkk.modules.workout.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkoutLogSetResponse {
    private String id;
    private String workoutLogId;
    private Integer setNumber;
    private Integer repsCompleted;
    private BigDecimal weightUsed;
    private Integer durationSeconds;
    private BigDecimal rpe;
    private Integer rir;
    private String notes;
}
