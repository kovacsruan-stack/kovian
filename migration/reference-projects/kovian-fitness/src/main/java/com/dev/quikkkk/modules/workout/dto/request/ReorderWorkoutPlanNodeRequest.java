package com.dev.quikkkk.modules.workout.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class ReorderWorkoutPlanNodeRequest {
    @NotNull
    @NotEmpty
    @Size(max = 100)
    private List<@NotNull String> nodeIds;
}
