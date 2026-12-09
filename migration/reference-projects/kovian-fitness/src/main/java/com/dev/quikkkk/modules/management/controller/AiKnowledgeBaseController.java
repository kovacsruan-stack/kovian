package com.dev.quikkkk.modules.management.controller;

import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.service.AiKnowledgeBaseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/professional/ai/knowledge")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AiKnowledgeBaseController {
    private final AiKnowledgeBaseService service;

    @GetMapping("/sources")
    public ResponseEntity<List<AiKnowledgeSource>> sources() {
        return ResponseEntity.ok(service.listSources());
    }

    @PostMapping("/sources")
    public ResponseEntity<AiKnowledgeSource> createSource(@RequestBody AiKnowledgeSource source) {
        return ResponseEntity.ok(service.createSource(source));
    }

    @PostMapping("/sources/{sourceId}/documents")
    public ResponseEntity<AiKnowledgeDocument> ingest(@PathVariable String sourceId, @RequestBody AiKnowledgeDocument document) {
        return ResponseEntity.ok(service.ingestDocument(sourceId, document));
    }

    @PostMapping("/documents/{documentId}/rebuild")
    public ResponseEntity<List<AiKnowledgeChunk>> rebuild(@PathVariable String documentId) {
        return ResponseEntity.ok(service.rebuildChunks(documentId));
    }

    @GetMapping("/documents/{documentId}/chunks")
    public ResponseEntity<List<AiKnowledgeChunk>> chunks(@PathVariable String documentId) {
        return ResponseEntity.ok(service.listChunks(documentId));
    }

    @GetMapping("/search")
    public ResponseEntity<List<AiKnowledgeChunk>> search(
            @RequestParam String q,
            @RequestParam(defaultValue="8") int limit,
            @RequestParam(required=false) String correlationId,
            @RequestParam(required=false) String clientId,
            @RequestParam(required=false) String actorId) {
        return ResponseEntity.ok(service.search(q, limit, correlationId, clientId, actorId));
    }

    @GetMapping("/audit/{correlationId}")
    public ResponseEntity<List<AiKnowledgeRetrievalAudit>> audit(@PathVariable String correlationId) {
        return ResponseEntity.ok(service.audit(correlationId));
    }
}
