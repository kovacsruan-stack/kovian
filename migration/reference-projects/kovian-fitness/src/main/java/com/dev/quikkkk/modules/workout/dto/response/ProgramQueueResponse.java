package com.dev.quikkkk.modules.workout.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProgramQueueResponse {
    private ClientWorkoutPlanResponse current;
    private List<ClientWorkoutPlanResponse> upcoming;
    private List<ClientWorkoutPlanResponse> history;
}
