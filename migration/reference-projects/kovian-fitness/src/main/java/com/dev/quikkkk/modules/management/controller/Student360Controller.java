package com.dev.quikkkk.modules.management.controller;

import com.dev.quikkkk.modules.management.service.Student360Service;
import com.dev.quikkkk.modules.management.service.Student360PerformanceService;
import com.dev.quikkkk.modules.management.service.Student360AdherenceService;
import com.dev.quikkkk.modules.management.service.Student360EvolutionService;
import com.dev.quikkkk.modules.management.service.Student360AttentionService;
import com.dev.quikkkk.modules.management.service.Student360ProfessionalContextService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/students")
@RequiredArgsConstructor
public class Student360Controller {
    private final Student360Service student360Service;
    private final Student360PerformanceService performanceService;
    private final Student360AdherenceService adherenceService;
    private final Student360EvolutionService evolutionService;
    private final Student360AttentionService attentionService;
    private final Student360ProfessionalContextService professionalContextService;

    @GetMapping("/{clientId}/360")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
    public ResponseEntity<Student360Service.Student360Response> getStudent360(@PathVariable String clientId) {
        return ResponseEntity.ok(student360Service.getStudent360(clientId));
    }

    @GetMapping("/{clientId}/360/timeline")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
    public ResponseEntity<java.util.List<Student360Service.Student360TimelineEvent>> getStudent360Timeline(
            @PathVariable String clientId,
            @RequestParam(defaultValue = "50") int limit) {
        return ResponseEntity.ok(student360Service.getTimeline(clientId, Math.min(100, Math.max(1, limit))));
    }

    @GetMapping("/{clientId}/360/performance")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
    public ResponseEntity<Student360PerformanceService.PerformanceSummary> getStudent360Performance(
            @PathVariable String clientId,
            @RequestParam(defaultValue = "90") int days) {
        return ResponseEntity.ok(performanceService.getSummary(clientId, Math.min(365, Math.max(1, days))));
    }

    @GetMapping("/{clientId}/360/adherence")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
    public ResponseEntity<Student360AdherenceService.AdherenceSummary> getStudent360Adherence(
            @PathVariable String clientId,
            @RequestParam(defaultValue = "90") int days) {
        return ResponseEntity.ok(adherenceService.getSummary(clientId, Math.min(365, Math.max(1, days))));
    }

    @GetMapping("/{clientId}/360/evolution")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
    public ResponseEntity<Student360EvolutionService.EvolutionSummary> getStudent360Evolution(
            @PathVariable String clientId,
            @RequestParam(defaultValue = "180") int days) {
        return ResponseEntity.ok(evolutionService.getSummary(clientId, Math.min(730, Math.max(1, days))));
    }

    @GetMapping("/{clientId}/360/attention")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
    public ResponseEntity<Student360AttentionService.AttentionSummary> getStudent360Attention(
            @PathVariable String clientId) {
        return ResponseEntity.ok(attentionService.getSummary(clientId));
    }

    @GetMapping("/{clientId}/360/professional-context")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
    public ResponseEntity<Student360ProfessionalContextService.ProfessionalContext> getStudent360ProfessionalContext(
            @PathVariable String clientId) {
        return ResponseEntity.ok(professionalContextService.getContext(clientId));
    }

    @GetMapping("/{clientId}/360/export")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
    public ResponseEntity<byte[]> exportStudent360(@PathVariable String clientId) {
        byte[] body = student360Service.exportStudent360(clientId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=aluno-360-" + clientId + ".csv")
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .body(body);
    }
}
