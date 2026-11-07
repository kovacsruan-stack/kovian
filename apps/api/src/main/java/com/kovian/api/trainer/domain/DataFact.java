package com.kovian.api.trainer.domain;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Objects;

/** A value with explicit source, confidence, observation time and coverage. */
public record DataFact<T>(
    T value,
    Source source,
    Confidence confidence,
    String observedAt,
    Completeness completeness
) {
    public DataFact {
        Objects.requireNonNull(source, "source is required");
        Objects.requireNonNull(confidence, "confidence is required");
        Objects.requireNonNull(completeness, "completeness is required");
        observedAt = requireText(observedAt, "observedAt");
        if (!observedAt.endsWith("Z")) {
            throw new IllegalArgumentException("observedAt must be a UTC ISO-8601 timestamp.");
        }
        try {
            Instant.parse(observedAt);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("observedAt must be a valid UTC ISO-8601 timestamp.", exception);
        }
    }

    public enum Source { MFIT_MCP, TRAINER_REPORT, STUDENT_REPORT, DERIVED }
    public enum Confidence { OBSERVED, REPORTED, INFERRED, RECOMMENDED }
    public enum Completeness { COMPLETE, PARTIAL, UNKNOWN }

    static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank.");
        }
        return value.trim();
    }
}
