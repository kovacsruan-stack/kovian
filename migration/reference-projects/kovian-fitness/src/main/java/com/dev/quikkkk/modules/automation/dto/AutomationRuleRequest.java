package com.dev.quikkkk.modules.automation.dto;

import com.dev.quikkkk.modules.automation.enums.AutomationTriggerType;
import jakarta.validation.constraints.*;

public record AutomationRuleRequest(
        @NotNull AutomationTriggerType triggerType,
        @NotBlank @Size(max = 160) String name,
        @NotBlank @Size(max = 5000) String messageTemplate,
        @Min(1) @Max(365) Integer thresholdDays,
        boolean enabled
) {}
