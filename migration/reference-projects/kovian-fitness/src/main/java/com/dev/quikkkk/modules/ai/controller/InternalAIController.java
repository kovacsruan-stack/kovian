package com.dev.quikkkk.modules.ai.controller;
import java.util.List;

import java.util.List;

import com.dev.quikkkk.modules.ai.dto.AIInsightResponse;
import com.dev.quikkkk.modules.ai.dto.AIMessageDraftRequest;
import com.dev.quikkkk.modules.ai.dto.AIWorkoutGenerationRequest;
import com.dev.quikkkk.modules.ai.service.InternalAIService;
import com.dev.quikkkk.modules.ai.service.AIRecommendationService;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/v1/ai")
@PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
public class InternalAIController {
    private final InternalAIService aiService;
    private final AIRecommendationService recommendationService;

    public InternalAIController(InternalAIService aiService, AIRecommendationService recommendationService) {
        this.aiService = aiService;
        this.recommendationService = recommendationService;
    }

    @GetMapping("/students/{client-id}/insight")
    public ResponseEntity<AIInsightResponse> studentInsight(@PathVariable("client-id") String clientId) {
        return ResponseEntity.ok(aiService.studentInsight(clientId));
    }

    @PostMapping("/students/{client-id}/message-draft")
    public ResponseEntity<AIInsightResponse> messageDraft(
            @PathVariable("client-id") String clientId,
            @Valid @RequestBody AIMessageDraftRequest request) {
        return ResponseEntity.ok(aiService.messageDraft(clientId, request));
    }

    @PostMapping("/workouts/generate")
    public ResponseEntity<AIInsightResponse> generateWorkout(@Valid @RequestBody AIWorkoutGenerationRequest request) {
        return ResponseEntity.ok(aiService.generateWorkout(request));
    }

    @GetMapping("/students/{client-id}/performance-summary")
    public ResponseEntity<AIInsightResponse> performanceSummary(@PathVariable("client-id") String clientId) {
        return ResponseEntity.ok(aiService.performanceSummary(clientId));
    }

    @GetMapping("/students/{client-id}/recommendations/signals")
    public ResponseEntity<List<java.util.Map<String,Object>>> recommendationSignals(@AuthenticationPrincipal UserPrincipal p, @PathVariable("client-id") String clientId) {
        return ResponseEntity.ok(recommendationService.deterministic(p, clientId));
    }

    @GetMapping("/students/{client-id}/recommendations/context")
    public ResponseEntity<java.util.Map<String,Object>> recommendationContext(@AuthenticationPrincipal UserPrincipal p, @PathVariable("client-id") String clientId) {
        return ResponseEntity.ok(recommendationService.context(p, clientId));
    }

    @PostMapping("/students/{client-id}/recommendations/generate")
    public ResponseEntity<AIInsightResponse> recommendation(@AuthenticationPrincipal UserPrincipal p, @PathVariable("client-id") String clientId, @RequestParam(required=false) String focus) {
        return ResponseEntity.ok(recommendationService.recommend(p, clientId, focus));
    }

    @GetMapping("/daily-summary")
    public ResponseEntity<AIInsightResponse> dailySummary() {
        return ResponseEntity.ok(aiService.dailySummary());
    }
}
