package com.dev.quikkkk.modules.membership.controller;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.membership.dto.request.CreatePlatformPaymentRequest;
import com.dev.quikkkk.modules.membership.dto.request.MarkPlatformPaymentPaidRequest;
import com.dev.quikkkk.modules.membership.dto.response.PlatformPaymentResponse;
import com.dev.quikkkk.modules.membership.service.IPlatformPaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/platform-payments")
@RequiredArgsConstructor
public class PlatformPaymentController {
    private final IPlatformPaymentService service;

    @PostMapping
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER')")
    public ResponseEntity<PlatformPaymentResponse> create(@Valid @RequestBody CreatePlatformPaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createForCurrentUser(request));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER')")
    public ResponseEntity<PageResponse<PlatformPaymentResponse>> me(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(service.getMyPayments(page, size));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PageResponse<PlatformPaymentResponse>> all(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(service.getAll(page, size));
    }

    @PatchMapping("/{paymentId}/paid")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PlatformPaymentResponse> markPaid(
            @PathVariable String paymentId,
            @Valid @RequestBody MarkPlatformPaymentPaidRequest request) {
        return ResponseEntity.ok(service.markPaid(paymentId, request));
    }
}
