package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.request.CreateExerciseRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdateExerciseRequest;
import com.dev.quikkkk.modules.workout.dto.response.ExerciseResponse;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.workout.enums.ExerciseCategory;
import com.dev.quikkkk.modules.workout.enums.MuscleGroup;
import com.dev.quikkkk.modules.workout.service.IExerciseService;
import com.dev.quikkkk.modules.workout.service.IExerciseIntelligenceService;
import com.dev.quikkkk.modules.workout.dto.request.CreateExerciseRelationshipRequest;
import com.dev.quikkkk.modules.workout.dto.response.ExerciseRelationshipResponse;
import java.util.List;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/exercises")
@RequiredArgsConstructor
public class ExerciseController {
    private final IExerciseService exerciseService;
    private final IExerciseIntelligenceService intelligenceService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<ExerciseResponse> createExercise(@Valid @RequestBody CreateExerciseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(exerciseService.createExercise(request));
    }

    @GetMapping("/{exercise-id}")
    public ResponseEntity<ExerciseResponse> findExerciseById(@PathVariable("exercise-id") String exerciseId) {
        return ResponseEntity.ok(exerciseService.findExerciseById(exerciseId));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ExerciseResponse>> findAllExercises(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ExerciseCategory category,
            @RequestParam(required = false) MuscleGroup muscle,
            @RequestParam(required = false) String equipment,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) Boolean hasVideo,
            @RequestParam(required = false) Boolean hasImage) {
        return ResponseEntity.ok(exerciseService.findAllExercisesWithFilters(page, size, search, category, muscle, equipment, difficulty, source, hasVideo, hasImage));
    }

    @GetMapping("/active")
    public ResponseEntity<PageResponse<ExerciseResponse>> findAllActiveExercises(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(exerciseService.findAllActiveExercises(page, size));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<PageResponse<ExerciseResponse>> findMyExercises(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(exerciseService.findMyExercises(page, size, search));
    }

    @GetMapping("/by-category/{category}")
    public ResponseEntity<PageResponse<ExerciseResponse>> findAllByCategory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @PathVariable ExerciseCategory category) {
        return ResponseEntity.ok(exerciseService.findAllExercisesByCategory(category, page, size));
    }

    @GetMapping("/by-muscle-group/{muscle-group}")
    public ResponseEntity<PageResponse<ExerciseResponse>> findAllByMuscleGroup(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @PathVariable("muscle-group") MuscleGroup muscleGroup) {
        return ResponseEntity.ok(exerciseService.findAllExercisesByMuscleGroup(muscleGroup, page, size));
    }

    @GetMapping("/{exercise-id}/relationships")
    public ResponseEntity<List<ExerciseRelationshipResponse>> relationships(@PathVariable("exercise-id") String exerciseId) {
        return ResponseEntity.ok(intelligenceService.listRelationships(exerciseId));
    }

    @GetMapping("/{exercise-id}/substitutions")
    public ResponseEntity<List<ExerciseRelationshipResponse>> substitutions(@PathVariable("exercise-id") String exerciseId) {
        return ResponseEntity.ok(intelligenceService.listSubstitutions(exerciseId));
    }

    @PostMapping("/{exercise-id}/relationships")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<ExerciseRelationshipResponse> createRelationship(@PathVariable("exercise-id") String exerciseId, @Valid @RequestBody CreateExerciseRelationshipRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(intelligenceService.createRelationship(exerciseId, request));
    }

    @DeleteMapping("/{exercise-id}/relationships/{relationship-id}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<Void> deleteRelationship(@PathVariable("exercise-id") String exerciseId, @PathVariable("relationship-id") String relationshipId) {
        intelligenceService.deleteRelationship(exerciseId, relationshipId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{exercise-id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<ExerciseResponse> updateExercise(
            @PathVariable("exercise-id") String exerciseId,
            @Valid @RequestBody UpdateExerciseRequest request) {
        return ResponseEntity.ok(exerciseService.updateExercise(exerciseId, request));
    }

    @PatchMapping("/{exercise-id}/activate")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<MessageResponse> activateExercise(@PathVariable("exercise-id") String exerciseId) {
        return ResponseEntity.ok(exerciseService.activateExercise(exerciseId));
    }

    @PatchMapping("/{exercise-id}/deactivate")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<MessageResponse> deactivateExercise(@PathVariable("exercise-id") String exerciseId) {
        return ResponseEntity.ok(exerciseService.deactivateExercise(exerciseId));
    }
}
