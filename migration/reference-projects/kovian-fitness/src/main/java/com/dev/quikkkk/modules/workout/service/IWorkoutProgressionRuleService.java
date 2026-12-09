package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.modules.workout.dto.request.UpsertWorkoutProgressionRuleRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutProgressionRuleResponse;

import java.util.List;

public interface IWorkoutProgressionRuleService {
    List<WorkoutProgressionRuleResponse> getRules(String workoutPlanExerciseId);
    WorkoutProgressionRuleResponse upsert(String workoutPlanExerciseId, UpsertWorkoutProgressionRuleRequest request);
    void delete(String workoutPlanExerciseId, Integer weekNumber);
}
