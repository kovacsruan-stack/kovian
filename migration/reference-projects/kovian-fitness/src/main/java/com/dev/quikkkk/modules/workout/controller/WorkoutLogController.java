package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.request.LogWorkoutRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdateLogWorkoutRequest;
import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutLogResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPerformanceHistoryResponse;
import com.dev.quikkkk.modules.workout.service.IWorkoutLogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/workout-logs")
@RequiredArgsConstructor
public class WorkoutLogController {
    private final IWorkoutLogService workoutLogService;

    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<WorkoutLogResponse> createWorkoutLog(@RequestBody @Valid LogWorkoutRequest request) {
        return ResponseEntity.ok(workoutLogService.createWorkoutLog(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PageResponse<WorkoutLogResponse>> getAllWorkoutLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(workoutLogService.getAllWorkoutLogs(safePage(page), safeSize(size)));
    }

    @GetMapping("/{workout-log-id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<WorkoutLogResponse> getWorkoutLogById(@PathVariable("workout-log-id") String workoutLogId) {
        return ResponseEntity.ok(workoutLogService.getWorkoutLogById(workoutLogId));
    }

    @GetMapping("/my-logs")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<PageResponse<WorkoutLogResponse>> getMyWorkoutLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(workoutLogService.getMyWorkoutLogs(safePage(page), safeSize(size)));
    }

    @GetMapping("/assignment/{assignment-id}")
    @PreAuthorize("hasAnyRole('TRAINER', 'ADMIN')")
    public ResponseEntity<PageResponse<WorkoutLogResponse>> getLogsByAssignment(
            @PathVariable("assignment-id") String assignmentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(workoutLogService.getLogsByAssignment(assignmentId, safePage(page), safeSize(size)));
    }

    @GetMapping("/exercise/{exercise-id}")
    @PreAuthorize("hasAnyRole('TRAINER', 'ADMIN')")
    public ResponseEntity<PageResponse<WorkoutLogResponse>> getLogsByExercise(
            @PathVariable("exercise-id") String exerciseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(workoutLogService.getLogsByExercise(exerciseId, safePage(page), safeSize(size)));
    }

    @GetMapping("/assignment/{assignment-id}/exercise/{exercise-id}/history")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'CLIENT')")
    public ResponseEntity<java.util.List<WorkoutPerformanceHistoryResponse>> getPerformanceHistory(
            @PathVariable("assignment-id") String assignmentId,
            @PathVariable("exercise-id") String exerciseId,
            @RequestParam(defaultValue = "5") int limit
    ) {
        return ResponseEntity.ok(workoutLogService.getPerformanceHistory(assignmentId, exerciseId, Math.min(20, Math.max(1, limit))));
    }

    @GetMapping("/date-range")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'CLIENT')")
    public ResponseEntity<PageResponse<WorkoutLogResponse>> getLogsByDateRange(
            @RequestParam LocalDate from,
            @RequestParam LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("from must be before or equal to to");
        }
        return ResponseEntity.ok(workoutLogService.getLogsByDateRange(from, to, safePage(page), safeSize(size)));
    }

    @PutMapping("/{workout-log-id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<WorkoutLogResponse> updateWorkoutLogById(
            @PathVariable("workout-log-id") String workoutLogId,
            @Valid @RequestBody UpdateLogWorkoutRequest request
    ) {
        return ResponseEntity.ok(workoutLogService.updateWorkoutLogById(workoutLogId, request));
    }
    private int safePage(int page) {
        return Math.max(0, page);
    }

    private int safeSize(int size) {
        return Math.min(100, Math.max(1, size));
    }
}
