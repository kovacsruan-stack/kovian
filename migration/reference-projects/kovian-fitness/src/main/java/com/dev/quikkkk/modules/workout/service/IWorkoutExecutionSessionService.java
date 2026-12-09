package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.modules.workout.dto.request.CompleteWorkoutExecutionRequest;
import com.dev.quikkkk.modules.workout.dto.request.StartWorkoutExecutionRequest;
import com.dev.quikkkk.modules.workout.dto.request.WorkoutExecutionHeartbeatRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutExecutionSessionResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutExecutionSummaryResponse;

import java.time.LocalDateTime;
import java.util.List;

public interface IWorkoutExecutionSessionService {
    WorkoutExecutionSessionResponse start(StartWorkoutExecutionRequest request);
    WorkoutExecutionSessionResponse get(String id);
    List<WorkoutExecutionSessionResponse> getMyActive();
    WorkoutExecutionSessionResponse pause(String id);
    WorkoutExecutionSessionResponse resume(String id);
    WorkoutExecutionSessionResponse heartbeat(String id, WorkoutExecutionHeartbeatRequest request);
    WorkoutExecutionSessionResponse complete(String id, CompleteWorkoutExecutionRequest request);
    WorkoutExecutionSessionResponse abandon(String id);
    WorkoutExecutionSummaryResponse summary(String id);
    int recoverStaleExecutions(LocalDateTime activeCutoff, LocalDateTime pausedCutoff);
}
