package com.dev.quikkkk.modules.management.controller;

import com.dev.quikkkk.modules.management.entity.FollowUpStatus;
import com.dev.quikkkk.modules.management.service.ProfessionalFollowUpService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/students")
@RequiredArgsConstructor
public class ProfessionalFollowUpController {
    private final ProfessionalFollowUpService service;
    private final com.dev.quikkkk.modules.management.repository.IProfessionalFollowUpAuditRepository auditRepository;

    @PostMapping("/{clientId}/follow-ups")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
    public ResponseEntity<ProfessionalFollowUpService.FollowUpResponse> create(
            @PathVariable String clientId,
            @RequestBody ProfessionalFollowUpService.CreateFollowUpRequest request) {
        return ResponseEntity.ok(service.create(clientId, request));
    }

    @GetMapping("/{clientId}/follow-ups")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
    public ResponseEntity<Page<ProfessionalFollowUpService.FollowUpResponse>> list(
            @PathVariable String clientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(service.list(clientId, page, size));
    }

    @GetMapping("/{clientId}/follow-ups/{followUpId}/history")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
    public ResponseEntity<Page<com.dev.quikkkk.modules.management.entity.ProfessionalFollowUpAudit>> history(
            @PathVariable String clientId, @PathVariable String followUpId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(auditRepository.findByFollowUpIdAndFollowUpClientIdOrderByCreatedDateDesc(
                followUpId, clientId, org.springframework.data.domain.PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100))));
    }

    @PatchMapping("/{clientId}/follow-ups/{followUpId}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
    public ResponseEntity<ProfessionalFollowUpService.FollowUpResponse> updateStatus(
            @PathVariable String clientId,
            @PathVariable String followUpId,
            @RequestParam FollowUpStatus status) {
        return ResponseEntity.ok(service.updateStatus(clientId, followUpId, status));
    }
}
