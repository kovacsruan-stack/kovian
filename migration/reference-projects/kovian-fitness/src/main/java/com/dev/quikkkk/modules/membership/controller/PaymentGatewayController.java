package com.dev.quikkkk.modules.membership.controller;

import com.dev.quikkkk.modules.membership.dto.request.CreateCheckoutRequest;
import com.dev.quikkkk.modules.membership.dto.response.CheckoutResponse;
import com.dev.quikkkk.modules.membership.service.PaymentGatewayService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/payment-gateway")
@RequiredArgsConstructor
public class PaymentGatewayController {
    private final PaymentGatewayService service;

    @PostMapping("/checkout")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<CheckoutResponse> checkout(@Valid @RequestBody CreateCheckoutRequest request) {
        return ResponseEntity.ok(service.createCheckout(request));
    }

    @GetMapping("/checkout/{paymentId}")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<CheckoutResponse> checkoutStatus(@PathVariable String paymentId) {
        return ResponseEntity.ok(service.getCheckoutStatus(paymentId));
    }

    @PostMapping("/checkout/{paymentId}/retry")
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
    public ResponseEntity<CheckoutResponse> retry(@PathVariable String paymentId) { return ResponseEntity.ok(service.retryCheckout(paymentId)); }

    @PostMapping("/checkout/{paymentId}/reconcile")
    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    public ResponseEntity<CheckoutResponse> reconcile(@PathVariable String paymentId) { return ResponseEntity.ok(service.reconcilePayment(paymentId)); }

    @PostMapping("/checkout/{paymentId}/refund")
    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    public ResponseEntity<CheckoutResponse> refund(@PathVariable String paymentId) { return ResponseEntity.ok(service.refundPayment(paymentId)); }

    @PostMapping("/webhooks/mercadopago")
    public ResponseEntity<Map<String, String>> mercadoPagoWebhook(
            @RequestParam(required = false) String id,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String topic,
            @RequestParam(name = "data.id", required = false) String dataId,
            @RequestHeader(name = "x-signature", required = false) String signature,
            @RequestHeader(name = "x-request-id", required = false) String requestId,
            @RequestBody String payload) {
        String resourceId = dataId != null ? dataId : id;
        String eventType = type != null ? type : topic;
        service.processMercadoPagoWebhook(id != null ? id : resourceId, eventType, resourceId, signature, requestId, payload);
        return ResponseEntity.ok(Map.of("status", "received"));
    }
}
