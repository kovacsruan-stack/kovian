package com.dev.quikkkk.modules.membership.dto.request;

import com.dev.quikkkk.modules.membership.enums.PaymentCurrency;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateCheckoutRequest {
    @NotBlank private String membershipId;
    @NotNull private PaymentCurrency currency;
    @jakarta.validation.constraints.Size(max = 120) private String idempotencyKey;
}
