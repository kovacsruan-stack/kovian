package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.response.ExercisePerformanceResponse;
import com.dev.quikkkk.modules.workout.service.IExercisePerformanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/workout-logs/assignment")
@RequiredArgsConstructor
public class ExercisePerformanceController {
    private final IExercisePerformanceService performanceService;

    @GetMapping("/{assignment-id}/exercise/{exercise-id}/performance")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'CLIENT')")
    public ResponseEntity<ExercisePerformanceResponse> getPerformance(
            @PathVariable("assignment-id") String assignmentId,
            @PathVariable("exercise-id") String exerciseId,
            @RequestParam(defaultValue = "12") int limit) {
        return ResponseEntity.ok(performanceService.getExercisePerformance(assignmentId, exerciseId, limit));
    }
}