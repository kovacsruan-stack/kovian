package com.dev.quikkkk.modules.membership.dto.response;

import com.dev.quikkkk.modules.membership.enums.PaymentCurrency;
import com.dev.quikkkk.modules.membership.enums.PaymentMethod;
import com.dev.quikkkk.modules.membership.enums.PaymentStatus;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Value
@Builder
public class FinancialPaymentResponse {
    String id;
    String clientId;
    String clientName;
    String membershipId;
    BigDecimal amount;
    PaymentCurrency currency;
    PaymentMethod method;
    PaymentStatus status;
    LocalDateTime dueDate;
    LocalDateTime paymentDate;
    LocalDateTime paidAt;
    String description;
}
