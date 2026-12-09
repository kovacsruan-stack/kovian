package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.request.UpsertWorkoutProgressionRuleRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutProgressionRuleResponse;
import com.dev.quikkkk.modules.workout.service.IWorkoutProgressionRuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workout-progressions")
@RequiredArgsConstructor
public class WorkoutProgressionRuleController {
    private final IWorkoutProgressionRuleService service;

    @GetMapping("/exercises/{exercise-id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<List<WorkoutProgressionRuleResponse>> getRules(@PathVariable("exercise-id") String exerciseId) {
        return ResponseEntity.ok(service.getRules(exerciseId));
    }

    @PutMapping("/exercises/{exercise-id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<WorkoutProgressionRuleResponse> upsert(
            @PathVariable("exercise-id") String exerciseId,
            @Valid @RequestBody UpsertWorkoutProgressionRuleRequest request) {
        return ResponseEntity.ok(service.upsert(exerciseId, request));
    }

    @DeleteMapping("/exercises/{exercise-id}/weeks/{week-number}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<Void> delete(
            @PathVariable("exercise-id") String exerciseId,
            @PathVariable("week-number") Integer weekNumber) {
        service.delete(exerciseId, weekNumber);
        return ResponseEntity.noContent().build();
    }
}
