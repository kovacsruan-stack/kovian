package com.dev.quikkkk.modules.workout.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public record WorkoutFeedbackDto(String id,String clientId,String workoutPlanId,String trainingSessionId,String executionSessionId,int rating,Integer difficulty,Integer energy,String comment,LocalDateTime createdDate){
 public record Request(String clientId,String workoutPlanId,String trainingSessionId,String executionSessionId,@Min(1) @Max(5) int rating,@Min(1) @Max(5) Integer difficulty,@Min(1) @Max(5) Integer energy,@Size(max=1000) String comment){}
}
