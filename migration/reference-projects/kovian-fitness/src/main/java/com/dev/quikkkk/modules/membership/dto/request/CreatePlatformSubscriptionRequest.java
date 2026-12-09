package com.dev.quikkkk.modules.membership.dto.request;

import com.dev.quikkkk.modules.membership.enums.PaymentCurrency;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreatePlatformSubscriptionRequest(
        @NotNull String userId,
        @NotNull @Positive BigDecimal monthlyPrice,
        @NotNull PaymentCurrency currency
) {}
