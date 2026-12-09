package com.dev.quikkkk.modules.membership.controller;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.membership.dto.request.CreatePlatformSubscriptionRequest;
import com.dev.quikkkk.modules.membership.dto.response.PlatformSubscriptionResponse;
import com.dev.quikkkk.modules.membership.service.IPlatformSubscriptionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/platform-subscriptions")
@RequiredArgsConstructor
public class PlatformSubscriptionController {
    private final IPlatformSubscriptionService service;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PlatformSubscriptionResponse> create(@Valid @RequestBody CreatePlatformSubscriptionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createPending(request));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER')")
    public ResponseEntity<PlatformSubscriptionResponse> me() {
        return ResponseEntity.ok(service.getMySubscription());
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PageResponse<PlatformSubscriptionResponse>> all(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(service.getAll(page, size));
    }

    @PatchMapping("/{subscriptionId}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PlatformSubscriptionResponse> activate(@PathVariable String subscriptionId) {
        return ResponseEntity.ok(service.activate(subscriptionId));
    }

    @PatchMapping("/{subscriptionId}/renew")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PlatformSubscriptionResponse> renew(@PathVariable String subscriptionId) {
        return ResponseEntity.ok(service.renew(subscriptionId));
    }

    @PatchMapping("/{subscriptionId}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PlatformSubscriptionResponse> cancel(@PathVariable String subscriptionId) {
        return ResponseEntity.ok(service.cancel(subscriptionId));
    }
}
