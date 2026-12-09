package com.dev.quikkkk.modules.membership.dto.request;

import com.dev.quikkkk.modules.membership.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public record MarkPlatformPaymentPaidRequest(
        @NotNull PaymentMethod method,
        String transactionReference
) {}
