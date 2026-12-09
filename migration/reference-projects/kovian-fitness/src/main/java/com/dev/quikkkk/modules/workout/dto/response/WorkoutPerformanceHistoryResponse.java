package com.dev.quikkkk.modules.workout.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkoutPerformanceHistoryResponse {
    private WorkoutLogResponse log;
    private List<WorkoutLogSetResponse> sets;
}
