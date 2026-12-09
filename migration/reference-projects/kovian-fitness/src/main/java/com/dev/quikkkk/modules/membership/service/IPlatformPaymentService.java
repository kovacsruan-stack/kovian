package com.dev.quikkkk.modules.membership.service;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.membership.dto.request.CreatePlatformPaymentRequest;
import com.dev.quikkkk.modules.membership.dto.request.MarkPlatformPaymentPaidRequest;
import com.dev.quikkkk.modules.membership.dto.response.PlatformPaymentResponse;

public interface IPlatformPaymentService {
    PlatformPaymentResponse createForCurrentUser(CreatePlatformPaymentRequest request);
    PlatformPaymentResponse markPaid(String paymentId, MarkPlatformPaymentPaidRequest request);
    PageResponse<PlatformPaymentResponse> getMyPayments(int page, int size);
    PageResponse<PlatformPaymentResponse> getAll(int page, int size);
}
