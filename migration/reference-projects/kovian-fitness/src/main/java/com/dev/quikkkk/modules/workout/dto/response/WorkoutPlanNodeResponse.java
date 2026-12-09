package com.dev.quikkkk.modules.workout.dto.response;

import com.dev.quikkkk.modules.workout.enums.WorkoutPlanNodeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkoutPlanNodeResponse {
    private String id;
    private String workoutPlanId;
    private String parentId;
    private WorkoutPlanNodeType nodeType;
    private String name;
    private String description;
    private Integer orderIndex;
    private Integer weekNumber;
    private Integer sessionNumber;
    private List<WorkoutPlanNodeResponse> children;
}
