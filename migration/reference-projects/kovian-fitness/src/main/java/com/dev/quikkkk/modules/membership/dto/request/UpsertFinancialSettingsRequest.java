package com.dev.quikkkk.modules.membership.dto.request;

import jakarta.validation.constraints.Pattern;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class UpsertFinancialSettingsRequest {
    String pixKey;
    String pixHolderName;
    String bankName;
    String bankHolderName;
    String iban;
    String bicSwift;
    String bankInstructions;
    @Pattern(regexp = "BRL|EUR|USD", message = "Supported currencies: BRL, EUR, USD")
    String defaultCurrency;
}
