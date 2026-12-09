package com.dev.quikkkk.modules.membership.controller;

import com.dev.quikkkk.modules.membership.dto.request.CreateAdminPaymentRequest;
import com.dev.quikkkk.modules.membership.dto.request.UpsertFinancialSettingsRequest;
import com.dev.quikkkk.modules.membership.dto.response.FinancialPaymentResponse;
import com.dev.quikkkk.modules.membership.dto.response.FinancialSettingsResponse;
import com.dev.quikkkk.modules.membership.enums.PaymentStatus;
import com.dev.quikkkk.modules.membership.service.FinancialManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/finance")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
public class FinancialManagementController {
    private final FinancialManagementService service;

    @GetMapping("/payments")
    public ResponseEntity<Page<FinancialPaymentResponse>> list(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) String clientId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(service.list(status, clientId, Math.max(0, page), Math.min(Math.max(1, size), 100)));
    }

    @PostMapping("/payments")
    public ResponseEntity<FinancialPaymentResponse> create(@Valid @RequestBody CreateAdminPaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createPayment(request));
    }

    @PatchMapping("/payments/{paymentId}/settle")
    public ResponseEntity<FinancialPaymentResponse> settle(@PathVariable String paymentId) {
        return ResponseEntity.ok(service.settle(paymentId));
    }

    @GetMapping("/settings")
    @PreAuthorize("hasRole('TRAINER')")
    public ResponseEntity<FinancialSettingsResponse> getSettings() { return ResponseEntity.ok(service.getSettings()); }

    @PutMapping("/settings")
    @PreAuthorize("hasRole('TRAINER')")
    public ResponseEntity<FinancialSettingsResponse> saveSettings(@Valid @RequestBody UpsertFinancialSettingsRequest request) { return ResponseEntity.ok(service.upsertSettings(request)); }
}
