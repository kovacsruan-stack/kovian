package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.modules.workout.dto.request.CreateWorkoutPlanNodeRequest;
import com.dev.quikkkk.modules.workout.dto.request.ReorderWorkoutPlanNodeRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanNodeResponse;
import com.dev.quikkkk.core.dto.MessageResponse;

import java.util.List;

public interface IWorkoutPlanNodeService {
    WorkoutPlanNodeResponse createNode(String planId, CreateWorkoutPlanNodeRequest request);
    List<WorkoutPlanNodeResponse> getTree(String planId);
    WorkoutPlanNodeResponse getNode(String planId, String nodeId);
    WorkoutPlanNodeResponse updateNode(String planId, String nodeId, CreateWorkoutPlanNodeRequest request);
    WorkoutPlanNodeResponse duplicateNode(String planId, String nodeId, String name);
    MessageResponse reorderNodes(String planId, String parentId, ReorderWorkoutPlanNodeRequest request);
    void deleteNode(String planId, String nodeId);
}
