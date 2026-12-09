package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.request.ProgressionAnalysisRequest;
import com.dev.quikkkk.modules.workout.dto.request.ProgressionSuggestionReviewRequest;
import com.dev.quikkkk.modules.workout.dto.response.ProgressionSuggestionResponse;
import com.dev.quikkkk.modules.workout.service.IProgressionSuggestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/progression/suggestions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
public class ProgressionSuggestionController {
    private final IProgressionSuggestionService suggestionService;

    @PostMapping("/analyze")
    public ResponseEntity<ProgressionSuggestionResponse> analyzeAndCreate(
            @Valid @RequestBody ProgressionAnalysisRequest request) {
        return ResponseEntity.ok(suggestionService.analyzeAndCreate(request));
    }

    @GetMapping("/assignment/{assignment-id}")
    public ResponseEntity<List<ProgressionSuggestionResponse>> listByAssignment(
            @PathVariable("assignment-id") String assignmentId) {
        return ResponseEntity.ok(suggestionService.listByAssignment(assignmentId));
    }

    @PatchMapping("/{suggestion-id}/review")
    public ResponseEntity<ProgressionSuggestionResponse> review(
            @PathVariable("suggestion-id") String suggestionId,
            @Valid @RequestBody ProgressionSuggestionReviewRequest request) {
        return ResponseEntity.ok(suggestionService.review(suggestionId, request));
    }

    @PostMapping("/{suggestion-id}/apply")
    public ResponseEntity<ProgressionSuggestionResponse> apply(
            @PathVariable("suggestion-id") String suggestionId) {
        return ResponseEntity.ok(suggestionService.apply(suggestionId));
    }
}
