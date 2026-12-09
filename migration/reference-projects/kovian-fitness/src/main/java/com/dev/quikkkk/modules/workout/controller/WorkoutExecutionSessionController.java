package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.request.*;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutExecutionSessionResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutExecutionSummaryResponse;
import com.dev.quikkkk.modules.workout.service.IWorkoutExecutionSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workout-execution-sessions")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CLIENT')")
public class WorkoutExecutionSessionController {
    private final IWorkoutExecutionSessionService service;
    private final MeterRegistry meters;

    @PostMapping("/start")
    public ResponseEntity<WorkoutExecutionSessionResponse> start(@Valid @RequestBody StartWorkoutExecutionRequest request) {
        var response = service.start(request); meters.counter("teamrk.workout.execution", "operation", "started").increment(); return ResponseEntity.ok(response);
    }

    @GetMapping("/my-active")
    public ResponseEntity<List<WorkoutExecutionSessionResponse>> myActive() {
        return ResponseEntity.ok(service.getMyActive());
    }

    @GetMapping("/{id}")
    public ResponseEntity<WorkoutExecutionSessionResponse> get(@PathVariable String id) {
        return ResponseEntity.ok(service.get(id));
    }

    @GetMapping("/{id}/summary")
    public ResponseEntity<WorkoutExecutionSummaryResponse> summary(@PathVariable String id) {
        return ResponseEntity.ok(service.summary(id));
    }

    @PostMapping("/{id}/pause")
    public ResponseEntity<WorkoutExecutionSessionResponse> pause(@PathVariable String id) {
        var response = service.pause(id); meters.counter("teamrk.workout.execution", "operation", "paused").increment(); return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/resume")
    public ResponseEntity<WorkoutExecutionSessionResponse> resume(@PathVariable String id) {
        var response = service.resume(id); meters.counter("teamrk.workout.execution", "operation", "resumed").increment(); return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/heartbeat")
    public ResponseEntity<WorkoutExecutionSessionResponse> heartbeat(
            @PathVariable String id,
            @Valid @RequestBody WorkoutExecutionHeartbeatRequest request) {
        return ResponseEntity.ok(service.heartbeat(id, request));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<WorkoutExecutionSessionResponse> complete(
            @PathVariable String id,
            @Valid @RequestBody CompleteWorkoutExecutionRequest request) {
        var response = service.complete(id, request); meters.counter("teamrk.workout.execution", "operation", "completed").increment(); return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/abandon")
    public ResponseEntity<WorkoutExecutionSessionResponse> abandon(@PathVariable String id) {
        var response = service.abandon(id); meters.counter("teamrk.workout.execution", "operation", "abandoned").increment(); return ResponseEntity.ok(response);
    }
}
