package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.workout.dto.request.WorkoutTemplateNameRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanResponse;
import com.dev.quikkkk.modules.workout.service.IWorkoutTemplateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/workout-templates")
@RequiredArgsConstructor
@PreAuthorize("hasRole('TRAINER')")
public class WorkoutTemplateController {
    private final IWorkoutTemplateService workoutTemplateService;

    @GetMapping
    public ResponseEntity<PageResponse<WorkoutPlanResponse>> getMyTemplates(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(workoutTemplateService.getMyTemplates(page, size));
    }

    @PostMapping("/from-plan/{plan-id}")
    public ResponseEntity<WorkoutPlanResponse> saveAsTemplate(
            @PathVariable("plan-id") String planId,
            @Valid @RequestBody WorkoutTemplateNameRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workoutTemplateService.saveAsTemplate(planId, request));
    }

    @PostMapping("/{template-id}/instantiate")
    public ResponseEntity<WorkoutPlanResponse> instantiateTemplate(
            @PathVariable("template-id") String templateId,
            @Valid @RequestBody WorkoutTemplateNameRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workoutTemplateService.instantiateTemplate(templateId, request));
    }

    @DeleteMapping("/{template-id}")
    public ResponseEntity<Void> archiveTemplate(@PathVariable("template-id") String templateId) {
        workoutTemplateService.archiveTemplate(templateId);
        return ResponseEntity.noContent().build();
    }
}
