package com.dev.quikkkk.modules.membership.dto.response;

import com.dev.quikkkk.modules.membership.enums.PaymentCurrency;
import com.dev.quikkkk.modules.membership.enums.PlatformSubscriptionStatus;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PlatformSubscriptionResponse(
        String id,
        String userId,
        String userEmail,
        String role,
        PlatformSubscriptionStatus status,
        BigDecimal monthlyPrice,
        PaymentCurrency currency,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime currentPeriodStart,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime currentPeriodEnd,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime cancelledAt
) {}
