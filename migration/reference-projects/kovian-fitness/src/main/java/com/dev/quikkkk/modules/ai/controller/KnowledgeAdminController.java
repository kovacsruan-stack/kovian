package com.dev.quikkkk.modules.ai.controller;

import com.dev.quikkkk.modules.ai.service.KnowledgeAdminService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/admin/ai/knowledge")
@PreAuthorize("hasRole('ADMIN')")
public class KnowledgeAdminController {
    private final KnowledgeAdminService service;
    public KnowledgeAdminController(KnowledgeAdminService service){this.service=service;}

    @GetMapping("/sources")
    public ResponseEntity<?> sources(){return ResponseEntity.ok(service.sources());}
    @GetMapping("/concepts")
    public ResponseEntity<?> concepts(){return ResponseEntity.ok(service.concepts());}
    @PostMapping("/sources")
    public ResponseEntity<?> source(@RequestBody Map<String,Object> body){return ResponseEntity.ok(service.createSource(body));}
    @PostMapping("/documents")
    public ResponseEntity<?> document(@RequestBody Map<String,Object> body){return ResponseEntity.ok(service.createDocument(body));}
    @PostMapping("/citations")
    public ResponseEntity<?> citation(@RequestBody Map<String,Object> body){return ResponseEntity.ok(service.createCitation(body));}
    @PostMapping("/evidence")
    public ResponseEntity<?> evidence(@RequestBody Map<String,Object> body){return ResponseEntity.ok(service.createEvidence(body));}
    @PostMapping("/relationships")
    public ResponseEntity<Void> relationship(@RequestBody Map<String,Object> body){service.createRelationship(body);return ResponseEntity.noContent().build();}
    @PostMapping("/concepts")
    public ResponseEntity<?> concept(@RequestBody Map<String,Object> body){return ResponseEntity.ok(service.createConcept(body));}
    @PostMapping("/chunks")
    public ResponseEntity<?> chunk(@RequestBody Map<String,Object> body){return ResponseEntity.ok(service.createChunk(body));}
    @PostMapping("/chunks/{chunkId}/concepts/{conceptId}")
    public ResponseEntity<Void> link(@PathVariable UUID chunkId,@PathVariable UUID conceptId){service.linkConcept(chunkId,conceptId);return ResponseEntity.noContent().build();}
    @PostMapping("/applicability")
    public ResponseEntity<Void> applicability(@RequestBody Map<String,Object> body){service.addApplicability(body);return ResponseEntity.noContent().build();}
    @PostMapping("/restrictions")
    public ResponseEntity<Void> restriction(@RequestBody Map<String,Object> body){service.addRestriction(body);return ResponseEntity.noContent().build();}
}