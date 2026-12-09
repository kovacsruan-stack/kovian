package com.kovian.api.trainer.mcp;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Validates physical plausible bounds and protects against prompt injection
 * on untrusted text fields returned from external MFIT records.
 */
@Component
public class MfitDataPlausibilityValidator {

    private static final Pattern PROMPT_INJECTION_PATTERN = Pattern.compile(
        "(?i)(ignore\\s+previous\\s+instructions|disregard\\s+all\\s+prior|system\\s*:|assistant\\s*:|\\[INST\\]|<\\|im_start\\|>|execute\\s+as\\s+admin)"
    );

    public record PhysicalMetricValidationResult(
        boolean plausible,
        boolean unitSpecified,
        String unit,
        List<String> warnings
    ) {}

    public PhysicalMetricValidationResult validateWeight(Double weightValue, String explicitUnit) {
        List<String> warnings = new ArrayList<>();
        boolean unitSpecified = explicitUnit != null && !explicitUnit.isBlank();
        String normalizedUnit = unitSpecified ? explicitUnit.trim().toUpperCase(Locale.ROOT) : "UNSPECIFIED";

        if (!unitSpecified) {
            warnings.add("Unit is unspecified. Do not presume kilograms or pounds without explicit provider unit.");
        }

        if (weightValue == null) {
            warnings.add("Weight value is null.");
            return new PhysicalMetricValidationResult(false, unitSpecified, normalizedUnit, warnings);
        }

        if (weightValue <= 0.0 || weightValue > 450.0) {
            warnings.add("Weight value " + weightValue + " is physically implausible.");
            return new PhysicalMetricValidationResult(false, unitSpecified, normalizedUnit, warnings);
        }

        return new PhysicalMetricValidationResult(warnings.isEmpty(), unitSpecified, normalizedUnit, warnings);
    }

    public PhysicalMetricValidationResult validateHeight(Double heightMeters) {
        List<String> warnings = new ArrayList<>();
        if (heightMeters == null || heightMeters < 0.45 || heightMeters > 2.60) {
            warnings.add("Height value " + heightMeters + "m is outside biologically plausible human bounds (0.45m - 2.60m).");
            return new PhysicalMetricValidationResult(false, true, "METERS", warnings);
        }
        return new PhysicalMetricValidationResult(true, true, "METERS", warnings);
    }

    public PhysicalMetricValidationResult validateBodyFatPercentage(Double fatPercentage) {
        List<String> warnings = new ArrayList<>();
        if (fatPercentage == null || fatPercentage < 2.0 || fatPercentage > 75.0) {
            warnings.add("Body fat percentage " + fatPercentage + "% is outside plausible human physiological range (2% - 75%).");
            return new PhysicalMetricValidationResult(false, true, "PERCENT", warnings);
        }
        return new PhysicalMetricValidationResult(true, true, "PERCENT", warnings);
    }

    public String sanitizeUntrustedStudentContent(String rawContent) {
        if (rawContent == null || rawContent.isBlank()) {
            return "";
        }
        // Redact prompt injection markers to ensure untrusted input is treated strictly as data
        String sanitized = PROMPT_INJECTION_PATTERN.matcher(rawContent).replaceAll("[REDACTED_PROMPT_INJECTION_ATTEMPT]");
        return sanitized.trim();
    }

    public boolean containsPromptInjectionAttempt(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        return PROMPT_INJECTION_PATTERN.matcher(text).find();
    }
}
