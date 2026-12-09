package com.dev.quikkkk.modules.management.controller;

import com.dev.quikkkk.modules.management.service.ContractTemplateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/contract-templates")
@RequiredArgsConstructor
public class ContractTemplateController {
    private final ContractTemplateService service;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<List<ContractTemplateService.ContractTemplateResponse>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ContractTemplateService.ContractTemplateResponse> create(
            @Valid @RequestBody ContractTemplateService.CreateContractTemplateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ContractTemplateService.ContractTemplateResponse> update(
            @PathVariable String id, @Valid @RequestBody ContractTemplateService.CreateContractTemplateRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @PatchMapping("/{id}/active")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ContractTemplateService.ContractTemplateResponse> setActive(
            @PathVariable String id, @RequestBody ActiveRequest request) {
        return ResponseEntity.ok(service.setActive(id, request.active()));
    }

    public record ActiveRequest(boolean active) {}
}
