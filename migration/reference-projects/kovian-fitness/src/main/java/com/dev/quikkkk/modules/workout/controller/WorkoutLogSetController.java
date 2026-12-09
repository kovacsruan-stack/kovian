package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.request.CreateWorkoutLogSetRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutLogSetResponse;
import com.dev.quikkkk.modules.workout.service.IWorkoutLogSetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workout-logs/{workout-log-id}/sets")
@RequiredArgsConstructor
public class WorkoutLogSetController {
    private final IWorkoutLogSetService setService;

    @PostMapping
    @PreAuthorize("hasAnyRole('CLIENT', 'TRAINER', 'ADMIN')")
    public ResponseEntity<WorkoutLogSetResponse> create(
            @PathVariable("workout-log-id") String workoutLogId,
            @Valid @RequestBody CreateWorkoutLogSetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(setService.create(workoutLogId, request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CLIENT', 'TRAINER', 'ADMIN')")
    public ResponseEntity<List<WorkoutLogSetResponse>> list(@PathVariable("workout-log-id") String workoutLogId) {
        return ResponseEntity.ok(setService.list(workoutLogId));
    }

    @PutMapping("/{set-id}")
    @PreAuthorize("hasAnyRole('CLIENT', 'TRAINER', 'ADMIN')")
    public ResponseEntity<WorkoutLogSetResponse> update(
            @PathVariable("workout-log-id") String workoutLogId,
            @PathVariable("set-id") String setId,
            @Valid @RequestBody CreateWorkoutLogSetRequest request) {
        return ResponseEntity.ok(setService.update(workoutLogId, setId, request));
    }

    @DeleteMapping("/{set-id}")
    @PreAuthorize("hasAnyRole('CLIENT', 'TRAINER', 'ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable("workout-log-id") String workoutLogId,
            @PathVariable("set-id") String setId) {
        setService.delete(workoutLogId, setId);
        return ResponseEntity.noContent().build();
    }
}
