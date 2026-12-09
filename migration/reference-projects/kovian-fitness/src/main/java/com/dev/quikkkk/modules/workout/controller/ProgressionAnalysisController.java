package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.request.ProgressionAnalysisRequest;
import com.dev.quikkkk.modules.workout.dto.response.ProgressionAnalysisResponse;
import com.dev.quikkkk.modules.workout.service.IProgressionAnalysisService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/progression")
@RequiredArgsConstructor
public class ProgressionAnalysisController {
    private final IProgressionAnalysisService progressionAnalysisService;

    @PostMapping("/analyze")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<ProgressionAnalysisResponse> analyze(
            @Valid @RequestBody ProgressionAnalysisRequest request) {
        return ResponseEntity.ok(progressionAnalysisService.analyze(request));
    }
}
