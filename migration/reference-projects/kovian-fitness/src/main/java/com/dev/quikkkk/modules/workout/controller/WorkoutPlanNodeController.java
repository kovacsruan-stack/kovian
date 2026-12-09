package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.modules.workout.dto.request.CreateWorkoutPlanNodeRequest;
import com.dev.quikkkk.modules.workout.dto.request.ReorderWorkoutPlanNodeRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanNodeResponse;
import com.dev.quikkkk.modules.workout.service.IWorkoutPlanNodeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workout-plans/{plan-id}/structure")
@RequiredArgsConstructor
public class WorkoutPlanNodeController {
    private final IWorkoutPlanNodeService nodeService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @workoutPlanAccessPolicy.isOwner(principal, #planId)")
    public ResponseEntity<WorkoutPlanNodeResponse> create(
            @PathVariable("plan-id") String planId,
            @Valid @RequestBody CreateWorkoutPlanNodeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(nodeService.createNode(planId, request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @workoutPlanAccessPolicy.isOwner(principal, #planId)")
    public ResponseEntity<List<WorkoutPlanNodeResponse>> tree(@PathVariable("plan-id") String planId) {
        return ResponseEntity.ok(nodeService.getTree(planId));
    }

    @GetMapping("/{node-id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @securityUtils.isPlanOwner(#planId)")
    public ResponseEntity<WorkoutPlanNodeResponse> get(
            @PathVariable("plan-id") String planId,
            @PathVariable("node-id") String nodeId) {
        return ResponseEntity.ok(nodeService.getNode(planId, nodeId));
    }

    @PutMapping("/{node-id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @securityUtils.isPlanOwner(#planId)")
    public ResponseEntity<WorkoutPlanNodeResponse> update(
            @PathVariable("plan-id") String planId,
            @PathVariable("node-id") String nodeId,
            @Valid @RequestBody CreateWorkoutPlanNodeRequest request) {
        return ResponseEntity.ok(nodeService.updateNode(planId, nodeId, request));
    }

    @PostMapping("/{node-id}/duplicate")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @securityUtils.isPlanOwner(#planId)")
    public ResponseEntity<WorkoutPlanNodeResponse> duplicate(
            @PathVariable("plan-id") String planId,
            @PathVariable("node-id") String nodeId,
            @RequestParam(required = false) String name) {
        return ResponseEntity.status(HttpStatus.CREATED).body(nodeService.duplicateNode(planId, nodeId, name));
    }

    @PatchMapping("/reorder")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @securityUtils.isPlanOwner(#planId)")
    public ResponseEntity<MessageResponse> reorder(
            @PathVariable("plan-id") String planId,
            @RequestParam(required = false) String parentId,
            @Valid @RequestBody ReorderWorkoutPlanNodeRequest request) {
        return ResponseEntity.ok(nodeService.reorderNodes(planId, parentId, request));
    }

    @DeleteMapping("/{node-id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @securityUtils.isPlanOwner(#planId)")
    public ResponseEntity<Void> delete(
            @PathVariable("plan-id") String planId,
            @PathVariable("node-id") String nodeId) {
        nodeService.deleteNode(planId, nodeId);
        return ResponseEntity.noContent().build();
    }
}
