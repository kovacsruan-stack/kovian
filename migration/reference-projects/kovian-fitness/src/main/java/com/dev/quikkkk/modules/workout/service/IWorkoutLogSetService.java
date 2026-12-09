package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.modules.workout.dto.request.CreateWorkoutLogSetRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutLogSetResponse;

import java.util.List;

public interface IWorkoutLogSetService {
    WorkoutLogSetResponse create(String workoutLogId, CreateWorkoutLogSetRequest request);
    List<WorkoutLogSetResponse> list(String workoutLogId);
    WorkoutLogSetResponse update(String workoutLogId, String setId, CreateWorkoutLogSetRequest request);
    void delete(String workoutLogId, String setId);
}
