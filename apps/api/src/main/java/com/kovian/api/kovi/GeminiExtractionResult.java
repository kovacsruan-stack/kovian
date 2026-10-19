package com.kovian.api.kovi;

import java.util.Objects;

/**
 * Encapsulates the structured outcome of a Gemini API interaction.
 */
public record GeminiExtractionResult(
        Status status,
        CustomerDraft customerDraft,
        String rawResponse,
        String errorMessage
) {
    public enum Status {
        SUCCESS,
        UNCONFIGURED,
        FAILED,
        RATE_LIMITED
    }

    public record CustomerDraft(
            String fullName,
            String email,
            String phone,
            String notes
    ) {}

    public static GeminiExtractionResult success(CustomerDraft draft, String rawResponse) {
        return new GeminiExtractionResult(Status.SUCCESS, Objects.requireNonNull(draft), rawResponse, null);
    }

    public static GeminiExtractionResult unconfigured(String message) {
        return new GeminiExtractionResult(Status.UNCONFIGURED, null, null, message);
    }

    public static GeminiExtractionResult rateLimited(String message) {
        return new GeminiExtractionResult(Status.RATE_LIMITED, null, null, message);
    }

    public static GeminiExtractionResult failed(String message) {
        return new GeminiExtractionResult(Status.FAILED, null, null, message);
    }
}
