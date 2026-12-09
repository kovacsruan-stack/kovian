package com.dev.quikkkk.modules.management.controller;

import com.dev.quikkkk.modules.management.dto.ActiveRequest;
import com.dev.quikkkk.modules.management.dto.ContractResponse;
import com.dev.quikkkk.modules.management.dto.CreateContractRequest;
import com.dev.quikkkk.modules.management.service.ContractService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/contracts")
@RequiredArgsConstructor
public class ContractController {
    private final ContractService contractService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<List<ContractResponse>> getMine() {
        return ResponseEntity.ok(contractService.getMine());
    }

    @GetMapping("/{contractId}")
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
    public ResponseEntity<ContractResponse> getOne(@PathVariable String contractId) {
        return ResponseEntity.ok(contractService.getOne(contractId));
    }

    @GetMapping("/client/{clientId}")
    @PreAuthorize("hasRole('ADMIN') || (hasRole('TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId))")
    public ResponseEntity<List<ContractResponse>> getByClient(@PathVariable String clientId) {
        return ResponseEntity.ok(contractService.getByClient(clientId));
    }

    @PostMapping("/client/{clientId}")
    @PreAuthorize("hasRole('ADMIN') || (hasRole('TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId))")
    public ResponseEntity<ContractResponse> create(
            @PathVariable String clientId,
            @Valid @RequestBody CreateContractRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contractService.create(clientId, request));
    }

    @PatchMapping("/{contractId}/accept")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<ContractResponse> accept(@PathVariable String contractId) {
        return ResponseEntity.ok(contractService.accept(contractId));
    }

    @PatchMapping("/{contractId}/active")
    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    public ResponseEntity<ContractResponse> setActive(
            @PathVariable String contractId,
            @Valid @RequestBody ActiveRequest request) {
        return ResponseEntity.ok(contractService.setActive(contractId, request));
    }
}
