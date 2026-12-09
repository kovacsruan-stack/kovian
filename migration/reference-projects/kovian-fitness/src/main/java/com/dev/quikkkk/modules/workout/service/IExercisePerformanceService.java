package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.modules.workout.dto.response.ExercisePerformanceResponse;

public interface IExercisePerformanceService {
    ExercisePerformanceResponse getExercisePerformance(String assignmentId, String exerciseId, int limit);
}