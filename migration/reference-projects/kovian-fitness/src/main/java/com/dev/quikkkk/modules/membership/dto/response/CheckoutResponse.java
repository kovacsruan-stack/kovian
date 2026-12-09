package com.dev.quikkkk.modules.membership.dto.response;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class CheckoutResponse {
    String paymentId;
    String provider;
    String providerPreferenceId;
    String checkoutUrl;
    String status;
}
