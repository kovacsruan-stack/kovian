package com.dev.quikkkk.modules.ai.controller;

import com.dev.quikkkk.modules.ai.dto.KnowledgeEvidenceResponse;
import com.dev.quikkkk.modules.ai.service.KnowledgeRetrievalService;
import com.dev.quikkkk.modules.ai.service.KnowledgeSafetyService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/ai/knowledge")
@PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
public class KnowledgeSafetyController {
    private final KnowledgeRetrievalService retrieval;
    private final KnowledgeSafetyService safety;

    public KnowledgeSafetyController(KnowledgeRetrievalService retrieval,KnowledgeSafetyService safety){
        this.retrieval=retrieval;this.safety=safety;
    }

    @GetMapping("/evidence")
    public ResponseEntity<KnowledgeEvidenceResponse> evidence(
            @RequestParam(required=false) String q,
            @RequestParam(required=false) String population,
            @RequestParam(required=false) String goal,
            @RequestParam(required=false) String sport,
            @RequestParam(required=false) String condition,
            @RequestParam(required=false) Integer age,
            @RequestParam(defaultValue="8") int limit){
        var evidence=retrieval.retrieve(q,population,goal,sport,condition,limit);
        var rules=safety.evaluate(condition,population,age);
        boolean referral=rules.stream().anyMatch(r->Boolean.TRUE.equals(r.get("referralRequired")));
        return ResponseEntity.ok(new KnowledgeEvidenceResponse(evidence,rules,!rules.isEmpty(),referral));
    }
}