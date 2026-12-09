package com.dev.quikkkk.modules.membership.dto.response;

import com.dev.quikkkk.modules.membership.enums.PaymentCurrency;
import com.dev.quikkkk.modules.membership.enums.PaymentMethod;
import com.dev.quikkkk.modules.membership.enums.PlatformPaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlatformPaymentResponse {
    private String id;
    private String userId;
    private String userEmail;
    private String subscriptionId;
    private BigDecimal amount;
    private PaymentCurrency currency;
    private PlatformPaymentStatus status;
    private PaymentMethod method;
    private LocalDateTime dueDate;
    private LocalDateTime paidAt;
    private LocalDateTime billingPeriodStart;
    private LocalDateTime billingPeriodEnd;
    private String description;
    private String transactionReference;
}
