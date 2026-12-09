package com.dev.quikkkk.modules.workout.dto.request;

import com.dev.quikkkk.modules.workout.enums.WorkoutPlanNodeType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CreateWorkoutPlanNodeRequest {
    @NotNull(message = "VALIDATION.WORKOUT_PLAN.NODE.TYPE.NOT_NULL")
    private WorkoutPlanNodeType nodeType;

    private String parentId;

    @NotBlank(message = "VALIDATION.WORKOUT_PLAN.NODE.NAME.NOT_BLANK")
    @Size(max = 160, message = "VALIDATION.WORKOUT_PLAN.NODE.NAME.SIZE")
    private String name;

    @Size(max = 5000, message = "VALIDATION.WORKOUT_PLAN.NODE.DESCRIPTION.SIZE")
    private String description;

    @NotNull(message = "VALIDATION.WORKOUT_PLAN.NODE.ORDER.NOT_NULL")
    @Min(value = 0, message = "VALIDATION.WORKOUT_PLAN.NODE.ORDER.MIN")
    private Integer orderIndex;

    @Min(value = 1, message = "VALIDATION.WORKOUT_PLAN.NODE.WEEK.MIN")
    private Integer weekNumber;

    @Min(value = 1, message = "VALIDATION.WORKOUT_PLAN.NODE.SESSION.MIN")
    private Integer sessionNumber;
}
