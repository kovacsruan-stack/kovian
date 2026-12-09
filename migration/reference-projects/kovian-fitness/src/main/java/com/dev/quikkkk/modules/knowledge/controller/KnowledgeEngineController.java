package com.dev.quikkkk.modules.knowledge.controller;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.knowledge.dto.KnowledgeDtos.*;
import com.dev.quikkkk.modules.knowledge.dto.KnowledgeRetrievalDtos.RetrievalRequest;
import com.dev.quikkkk.modules.knowledge.dto.KnowledgeRetrievalDtos.RetrievalResponse;
import com.dev.quikkkk.modules.knowledge.service.IKnowledgeEngineService;
import com.dev.quikkkk.modules.knowledge.service.IKnowledgeRetrievalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/knowledge")
@RequiredArgsConstructor
public class KnowledgeEngineController {
    private final IKnowledgeEngineService service;
    private final IKnowledgeRetrievalService retrieval;

    @PostMapping("/sources")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<SourceResponse> source(@Valid @RequestBody SourceRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createSource(r));
    }

    @GetMapping("/sources")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<PageResponse<SourceResponse>> sources(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(service.listSources(page, size));
    }

    @PostMapping("/documents")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<DocumentResponse> document(@Valid @RequestBody DocumentRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createDocument(r));
    }

    @GetMapping("/sources/{sourceId}/documents")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<PageResponse<DocumentResponse>> documents(
            @PathVariable String sourceId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(service.listDocuments(sourceId, page, size));
    }

    @PostMapping("/chunks")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<ChunkResponse> chunk(@Valid @RequestBody ChunkRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createChunk(r));
    }

    @GetMapping("/documents/{documentId}/chunks")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<PageResponse<ChunkResponse>> chunks(
            @PathVariable String documentId,
            @RequestParam(required = false) String concept,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(service.listChunks(documentId, concept, page, size));
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<List<ChunkResponse>> search(@RequestParam String q) {
        return ResponseEntity.ok(service.search(q));
    }

    @PostMapping("/retrieval")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<RetrievalResponse> retrieval(@Valid @RequestBody RetrievalRequest request) {
        return ResponseEntity.ok(this.retrieval.retrieve(request));
    }

    @PostMapping("/relations")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<RelationResponse> relation(@Valid @RequestBody RelationRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createRelation(r));
    }

    @GetMapping("/chunks/{chunkId}/relations")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<List<RelationResponse>> relations(@PathVariable String chunkId) {
        return ResponseEntity.ok(service.relations(chunkId));
    }

    @GetMapping("/chunks/{chunkId}/graph")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<GraphResponse> graph(
            @PathVariable String chunkId,
            @RequestParam(defaultValue = "2") int depth) {
        return ResponseEntity.ok(service.graph(chunkId, depth));
    }

    @PostMapping("/documents/{documentId}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<GovernanceResponse> approve(@PathVariable String documentId) {
        return ResponseEntity.ok(service.approveDocument(documentId));
    }

    @PostMapping("/documents/{documentId}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<GovernanceResponse> archive(@PathVariable String documentId) {
        return ResponseEntity.ok(service.archiveDocument(documentId));
    }
}
