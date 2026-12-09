package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.request.AddExerciseToPlanRequest;
import com.dev.quikkkk.modules.workout.dto.request.AssignWorkoutPlanRequest;
import com.dev.quikkkk.modules.workout.dto.request.CreateWorkoutPlanRequest;
import com.dev.quikkkk.modules.workout.dto.request.ReorderWorkoutPlanExerciseRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdatePlanExerciseRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdateWorkoutPlanRequest;
import com.dev.quikkkk.modules.workout.dto.response.ClientWorkoutPlanResponse;
import com.dev.quikkkk.modules.workout.dto.response.EffectiveWorkoutPlanExerciseResponse;
import com.dev.quikkkk.modules.workout.dto.response.ProgramQueueResponse;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanExerciseResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanPublicationValidationResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanResponse;
import com.dev.quikkkk.modules.workout.enums.DifficultyLevel;
import com.dev.quikkkk.modules.workout.service.IClientWorkoutPlanService;
import com.dev.quikkkk.modules.workout.service.IWorkoutPlanExerciseService;
import com.dev.quikkkk.modules.workout.service.IWorkoutPlanService;
import com.dev.quikkkk.modules.ai.service.AIProgramGovernanceService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workout-plans")
@Validated
@RequiredArgsConstructor
public class WorkoutPlanController {
    private final IWorkoutPlanService workoutPlanService;
    private final IWorkoutPlanExerciseService workoutPlanExerciseService;
    private final IClientWorkoutPlanService clientWorkoutPlanService;
    private final AIProgramGovernanceService aiProgramGovernanceService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<WorkoutPlanResponse> createWorkoutPlan(@Valid @RequestBody CreateWorkoutPlanRequest request) { return ResponseEntity.status(HttpStatus.CREATED).body(workoutPlanService.createWorkoutPlan(request)); }
    @PostMapping("/{plan-id}/exercises")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @workoutPlanAccessPolicy.isOwner(principal, #planId)")
    public ResponseEntity<WorkoutPlanExerciseResponse> addExerciseToPlan(@PathVariable("plan-id") String planId, @Valid @RequestBody AddExerciseToPlanRequest request) { return ResponseEntity.ok(workoutPlanExerciseService.addExerciseToPlan(planId, request)); }
    @PostMapping("/{plan-id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @workoutPlanAccessPolicy.isOwner(principal, #planId)")
    public ResponseEntity<ClientWorkoutPlanResponse> assignPlanToClient(@RequestBody @Valid AssignWorkoutPlanRequest request, @PathVariable("plan-id") String planId) { return ResponseEntity.ok(clientWorkoutPlanService.assignPlanToClient(request, planId)); }
    @PostMapping("/{plan-id}/duplicate")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @workoutPlanAccessPolicy.isOwner(principal, #planId)")
    public ResponseEntity<WorkoutPlanResponse> duplicateWorkoutPlan(@PathVariable("plan-id") String planId, @RequestParam(required = false) String name) { return ResponseEntity.status(HttpStatus.CREATED).body(workoutPlanService.duplicateWorkoutPlan(planId, name)); }
    @GetMapping
    public ResponseEntity<PageResponse<WorkoutPlanResponse>> getAllWorkoutPlans(@RequestParam(defaultValue = "0") @Min(0) int page, @RequestParam(defaultValue = "10") @Min(1) int size, @RequestParam(required = false) DifficultyLevel difficulty) { return ResponseEntity.ok(workoutPlanService.getAllWorkoutPlans(safePage(page), safeSize(size), difficulty)); }
    @GetMapping("/{workout-plan-id}")
    public ResponseEntity<WorkoutPlanResponse> getWorkoutPlanById(@PathVariable("workout-plan-id") String workoutPlanId) { return ResponseEntity.ok(workoutPlanService.getWorkoutPlanById(workoutPlanId)); }
    @GetMapping("/my-plans")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<PageResponse<WorkoutPlanResponse>> getMyPlans(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) { return ResponseEntity.ok(workoutPlanService.getMyPlans(safePage(page), safeSize(size))); }
    @GetMapping("/trainer/{trainer-id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PageResponse<WorkoutPlanResponse>> getTrainerPlans(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size, @PathVariable("trainer-id") String trainerId) { return ResponseEntity.ok(workoutPlanService.getTrainerPlans(safePage(page), safeSize(size), trainerId)); }
    @GetMapping("/assignments")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<PageResponse<ClientWorkoutPlanResponse>> getAssignedPlans(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) { return ResponseEntity.ok(clientWorkoutPlanService.getAssignedPlans(safePage(page), safeSize(size))); }
    @GetMapping("/assignments/{assignment-id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<ClientWorkoutPlanResponse> getAssignedPlanById(@PathVariable("assignment-id") String assignmentId) { return ResponseEntity.ok(clientWorkoutPlanService.getAssignedPlanById(assignmentId)); }
    @GetMapping("/assignments/{assignment-id}/prescription")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<List<EffectiveWorkoutPlanExerciseResponse>> getAssignmentPrescription(
            @PathVariable("assignment-id") String assignmentId,
            @RequestParam(required = false) Integer week,
            @RequestParam(required = false) Integer session) {
        return ResponseEntity.ok(clientWorkoutPlanService.getAssignmentPrescription(assignmentId, positiveOrNull(week), positiveOrNull(session)));
    }
    @GetMapping("/assignments/client/{client-id}/queue")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<ProgramQueueResponse> getClientProgramQueue(@PathVariable("client-id") String clientId) { return ResponseEntity.ok(clientWorkoutPlanService.getClientProgramQueue(clientId)); }
    @GetMapping("/my-assignments")
    public ResponseEntity<List<ClientWorkoutPlanResponse>> getMyAssignments() { return ResponseEntity.ok(clientWorkoutPlanService.getMyAssignments()); }
    @GetMapping("/my-assignments/active")
    public ResponseEntity<List<ClientWorkoutPlanResponse>> getMyActiveAssignments() { return ResponseEntity.ok(clientWorkoutPlanService.getMyActiveAssignments()); }
    @GetMapping("/my-assignments/queue")
    public ResponseEntity<ProgramQueueResponse> getMyProgramQueue() { return ResponseEntity.ok(clientWorkoutPlanService.getMyProgramQueue()); }
    @GetMapping("/my-assignments/{assignment-id}")
    public ResponseEntity<ClientWorkoutPlanResponse> getMyAssignmentById(@PathVariable("assignment-id") String assignmentId) { return ResponseEntity.ok(clientWorkoutPlanService.getMyAssignmentById(assignmentId)); }
    @GetMapping("/my-assignments/{assignment-id}/prescription")
    public ResponseEntity<List<EffectiveWorkoutPlanExerciseResponse>> getMyAssignmentPrescription(
            @PathVariable("assignment-id") String assignmentId,
            @RequestParam(required = false) Integer week,
            @RequestParam(required = false) Integer session) {
        return ResponseEntity.ok(clientWorkoutPlanService.getAssignmentPrescription(assignmentId, positiveOrNull(week), positiveOrNull(session)));
    }
    @PutMapping("/{workout-plan-id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @workoutPlanAccessPolicy.isOwner(principal, #workoutPlanId)")
    public ResponseEntity<WorkoutPlanResponse> updateWorkoutPlanById(@PathVariable("workout-plan-id") String workoutPlanId, @RequestBody @Valid UpdateWorkoutPlanRequest request) { return ResponseEntity.ok(workoutPlanService.updateWorkoutById(workoutPlanId, request)); }
    @PutMapping("/{workout-plan-id}/exercises/{exercise-id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @workoutPlanAccessPolicy.isOwner(principal, #workoutPlanId)")
    public ResponseEntity<WorkoutPlanExerciseResponse> updateWorkoutPlanExerciseById(@PathVariable("workout-plan-id") String workoutPlanId, @PathVariable("exercise-id") String exerciseId, @Valid @RequestBody UpdatePlanExerciseRequest request) { return ResponseEntity.ok(workoutPlanExerciseService.updatePlanExercise(workoutPlanId, exerciseId, request)); }
    @GetMapping("/{workout-plan-id}/publication-validation")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @workoutPlanAccessPolicy.isOwner(principal, #workoutPlanId)")
    public ResponseEntity<WorkoutPlanPublicationValidationResponse> validateForPublication(
            @PathVariable("workout-plan-id") String workoutPlanId) {
        return ResponseEntity.ok(workoutPlanService.validateForPublication(workoutPlanId));
    }

    @GetMapping("/{workout-plan-id}/ai-governance")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @workoutPlanAccessPolicy.isOwner(principal, #workoutPlanId)")
    public ResponseEntity<List<java.util.Map<String, Object>>> getAIProgramGovernanceTimeline(
            @PathVariable("workout-plan-id") String workoutPlanId) {
        return ResponseEntity.ok(aiProgramGovernanceService.getTimeline(workoutPlanId));
    }

    @PatchMapping("/{workout-plan-id}/activate")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @securityUtils.isPlanOwner(#workoutPlanId)")
    public ResponseEntity<MessageResponse> activateWorkoutPlan(@PathVariable("workout-plan-id") String workoutPlanId) { return ResponseEntity.ok(workoutPlanService.activateWorkoutPlan(workoutPlanId)); }
    @PatchMapping("/{workout-plan-id}/deactivate")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @securityUtils.isPlanOwner(#workoutPlanId)")
    public ResponseEntity<MessageResponse> deactivateWorkoutPlan(@PathVariable("workout-plan-id") String workoutPlanId) { return ResponseEntity.ok(workoutPlanService.deactivateWorkoutPlan(workoutPlanId)); }
    @PatchMapping("/{workout-plan-id}/exercises/reorder")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @securityUtils.isPlanOwner(#workoutPlanId)")
    public ResponseEntity<MessageResponse> reorderExercises(@PathVariable("workout-plan-id") String workoutPlanId, @Valid @RequestBody ReorderWorkoutPlanExerciseRequest request) { return ResponseEntity.ok(workoutPlanExerciseService.reorderExercises(workoutPlanId, request)); }
    @PatchMapping("/assignments/{assignment-id}/start")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'CLIENT')")
    public ResponseEntity<MessageResponse> startAssignment(@PathVariable("assignment-id") String assignmentId) { return ResponseEntity.ok(clientWorkoutPlanService.startAssignment(assignmentId)); }
    @PatchMapping("/assignments/{assignment-id}/complete")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'CLIENT')")
    public ResponseEntity<MessageResponse> completeAssignment(@PathVariable("assignment-id") String assignmentId) { return ResponseEntity.ok(clientWorkoutPlanService.completeAssignment(assignmentId)); }
    @PatchMapping("/assignments/{assignment-id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'CLIENT')")
    public ResponseEntity<MessageResponse> cancelAssignment(@PathVariable("assignment-id") String assignmentId) { return ResponseEntity.ok(clientWorkoutPlanService.cancelAssignment(assignmentId)); }
    @DeleteMapping("/{workout-plan-id}/exercises/{exercise-id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @securityUtils.isPlanOwner(#workoutPlanId)")
    public ResponseEntity<MessageResponse> deletePlanExercise(
            @PathVariable("workout-plan-id") String workoutPlanId,
            @PathVariable("exercise-id") String exerciseId,
            @RequestParam(required = false) Integer day,
            @RequestParam(required = false) String structureNodeId) {
        return ResponseEntity.ok(workoutPlanExerciseService.deletePlanExercise(workoutPlanId, exerciseId, day, structureNodeId));
    }
    private int safePage(int page) {
        return Math.max(0, page);
    }

    private int safeSize(int size) {
        return Math.min(100, Math.max(1, size));
    }

    private Integer positiveOrNull(Integer value) {
        return value == null ? null : Math.max(1, value);
    }
}

