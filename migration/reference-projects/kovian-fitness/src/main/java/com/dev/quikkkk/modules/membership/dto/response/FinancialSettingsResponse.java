package com.dev.quikkkk.modules.membership.dto.response;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class FinancialSettingsResponse {
    String id;
    String trainerId;
    String pixKey;
    String pixHolderName;
    String bankName;
    String bankHolderName;
    String iban;
    String bicSwift;
    String bankInstructions;
    String defaultCurrency;
}
