package com.dev.quikkkk.modules.membership.service;

import com.dev.quikkkk.modules.membership.dto.request.CreateCheckoutRequest;
import com.dev.quikkkk.modules.membership.dto.response.CheckoutResponse;

public interface PaymentGatewayService {
    CheckoutResponse createCheckout(CreateCheckoutRequest request);
    CheckoutResponse getCheckoutStatus(String paymentId);
    void processMercadoPagoWebhook(String eventId, String eventType, String resourceId, String signature, String requestId, String payload);
    CheckoutResponse retryCheckout(String paymentId);
    CheckoutResponse reconcilePayment(String paymentId);
    CheckoutResponse refundPayment(String paymentId);
}
