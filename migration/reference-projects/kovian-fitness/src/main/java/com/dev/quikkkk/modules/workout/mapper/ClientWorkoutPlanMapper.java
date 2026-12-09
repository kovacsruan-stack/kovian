package com.dev.quikkkk.modules.workout.mapper;

import com.dev.quikkkk.modules.workout.dto.request.AssignWorkoutPlanRequest;
import com.dev.quikkkk.modules.workout.dto.response.ClientWorkoutPlanResponse;
import com.dev.quikkkk.modules.user.dto.response.TrainerShortResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanShortResponse;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class ClientWorkoutPlanMapper {
    public ClientWorkoutPlan toEntity(AssignWorkoutPlanRequest request, WorkoutPlan plan, ClientProfile client) {
        return ClientWorkoutPlan.builder()
                .assignedDate(LocalDateTime.now())
                .startDate(request.getStartDate())
                .status(ClientWorkoutStatus.ASSIGNED)
                .completionPercentage(0.0)
                .client(client)
                .workoutPlan(plan)
                .createdBy("SYSTEM")
                .build();
    }

    public ClientWorkoutPlanResponse toResponse(ClientWorkoutPlan clientWorkoutPlan) {
        int durationWeeks = clientWorkoutPlan.getWorkoutPlan().getDurationWeeks() == null
                ? 0 : Math.max(0, clientWorkoutPlan.getWorkoutPlan().getDurationWeeks());
        int sessionsPerWeek = clientWorkoutPlan.getWorkoutPlan().getSessionsPerWeek() == null
                ? 0 : Math.max(0, clientWorkoutPlan.getWorkoutPlan().getSessionsPerWeek());
        int totalWorkouts = durationWeeks * sessionsPerWeek;
        double completion = clientWorkoutPlan.getCompletionPercentage() == null ? 0.0 : clientWorkoutPlan.getCompletionPercentage();
        int completedWorkouts = totalWorkouts == 0
                ? 0
                : Math.min(totalWorkouts, (int) Math.round(totalWorkouts * completion / 100.0));

        return ClientWorkoutPlanResponse.builder()
                .id(clientWorkoutPlan.getId())
                .workoutPlan(
                        WorkoutPlanShortResponse.builder()
                                .id(clientWorkoutPlan.getWorkoutPlan().getId())
                                .name(clientWorkoutPlan.getWorkoutPlan().getName())
                                .difficultyLevel(clientWorkoutPlan.getWorkoutPlan().getDifficultyLevel())
                                .durationWeeks(clientWorkoutPlan.getWorkoutPlan().getDurationWeeks())
                                .sessionsPerWeek(clientWorkoutPlan.getWorkoutPlan().getSessionsPerWeek())
                                .trainer(
                                        TrainerShortResponse.builder()
                                                .trainerId(clientWorkoutPlan.getWorkoutPlan().getTrainer().getId())
                                                .firstname(clientWorkoutPlan.getWorkoutPlan().getTrainer().getFirstname())
                                                .lastname(clientWorkoutPlan.getWorkoutPlan().getTrainer().getLastname())
                                                .build()
                                )
                                .build()
                )
                .assignedDate(clientWorkoutPlan.getAssignedDate())
                .startDate(clientWorkoutPlan.getStartDate())
                .endDate(clientWorkoutPlan.getEndDate())
                .status(clientWorkoutPlan.getStatus())
                .completionPercentage(clientWorkoutPlan.getCompletionPercentage())
                .totalWorkouts(totalWorkouts)
                .completedWorkouts(completedWorkouts)
                .build();
    }
}
