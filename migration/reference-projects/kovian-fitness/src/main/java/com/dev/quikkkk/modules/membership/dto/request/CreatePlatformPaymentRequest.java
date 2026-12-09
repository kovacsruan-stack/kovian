package com.dev.quikkkk.modules.membership.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CreatePlatformPaymentRequest(
        @NotBlank String subscriptionId
) {}
