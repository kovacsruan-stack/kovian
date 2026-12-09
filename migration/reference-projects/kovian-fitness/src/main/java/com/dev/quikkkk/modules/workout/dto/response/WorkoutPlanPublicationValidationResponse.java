package com.dev.quikkkk.modules.workout.dto.response;

import lombok.Builder;
import lombok.Value;

import java.util.List;

@Value
@Builder
public class WorkoutPlanPublicationValidationResponse {
    boolean valid;
    List<String> errors;
    List<String> warnings;
}
