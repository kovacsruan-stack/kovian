package com.dev.quikkkk.modules.ai.controller;

import com.dev.quikkkk.modules.ai.service.KnowledgeRetrievalService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/ai/knowledge")
public class KnowledgeController {
    private final KnowledgeRetrievalService retrieval;

    public KnowledgeController(KnowledgeRetrievalService retrieval) { this.retrieval = retrieval; }

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<List<Map<String,Object>>> search(
            @RequestParam(required=false) String q,
            @RequestParam(required=false) String population,
            @RequestParam(required=false) String goal,
            @RequestParam(required=false) String sport,
            @RequestParam(required=false) String condition,
            @RequestParam(defaultValue="8") int limit) {
        return ResponseEntity.ok(retrieval.retrieve(q, population, goal, sport, condition, limit));
    }
}