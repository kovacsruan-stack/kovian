package com.dev.quikkkk.modules.workout.controller;
import com.dev.quikkkk.modules.workout.dto.response.ExercisePerformanceDetailResponse;
import com.dev.quikkkk.modules.workout.service.ExercisePerformanceDetailService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1/workout-logs/assignment")
@RequiredArgsConstructor
public class ExercisePerformanceDetailController {
 private final ExercisePerformanceDetailService service;
 @GetMapping("/{assignment-id}/exercise/{exercise-id}/performance/detail")
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER','CLIENT')")
 public ResponseEntity<ExercisePerformanceDetailResponse> get(@PathVariable("assignment-id") String assignmentId,@PathVariable("exercise-id") String exerciseId,@RequestParam(defaultValue="12") int sessions){
  return ResponseEntity.ok(service.get(assignmentId,exerciseId,sessions));
 }
}