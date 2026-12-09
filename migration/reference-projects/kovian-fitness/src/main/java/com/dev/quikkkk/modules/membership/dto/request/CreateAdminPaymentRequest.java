package com.dev.quikkkk.modules.membership.dto.request;

import com.dev.quikkkk.modules.membership.enums.PaymentCurrency;
import com.dev.quikkkk.modules.membership.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Value
@Builder
public class CreateAdminPaymentRequest {
    @NotNull String clientId;
    String membershipId;
    @NotNull @Positive BigDecimal amount;
    @NotNull PaymentCurrency currency;
    @NotNull PaymentMethod method;
    LocalDateTime dueDate;
    boolean paid;
    @Size(max = 500) String description;
    String transactionHash;
}
