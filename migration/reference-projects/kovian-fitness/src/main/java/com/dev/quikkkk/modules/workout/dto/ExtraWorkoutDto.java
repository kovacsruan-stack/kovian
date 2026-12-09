package com.dev.quikkkk.modules.workout.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public record ExtraWorkoutDto(String id,String clientId,String trainerId,String title,String description,String workoutPlanId,LocalDateTime availableFrom,LocalDateTime availableUntil,String status){
    public record Request(@NotBlank String clientId,@NotBlank @Size(max=160) String title,@Size(max=10000) String description,String workoutPlanId,LocalDateTime availableFrom,LocalDateTime availableUntil){}
}
