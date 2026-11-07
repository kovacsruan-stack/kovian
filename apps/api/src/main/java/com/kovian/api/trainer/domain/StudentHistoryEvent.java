package com.kovian.api.trainer.domain;

import static com.kovian.api.trainer.domain.DataFact.requireText;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.UUID;

/** Immutable, tenant-scoped history event. IDs are internal UUIDs, not names or email addresses. */
public record StudentHistoryEvent(
    UUID id, UUID tenantId, UUID studentId, EventType type,
    String occurredAt, String recordedAt, DataFact.Source source,
    DataFact.Confidence confidence, DataFact.Completeness completeness,
    String summary, String externalReference, UUID correlationId
) {
    public StudentHistoryEvent {
        Objects.requireNonNull(id, "id is required");
        Objects.requireNonNull(tenantId, "tenantId is required");
        Objects.requireNonNull(studentId, "studentId is required");
        Objects.requireNonNull(type, "type is required");
        Objects.requireNonNull(source, "source is required");
        Objects.requireNonNull(confidence, "confidence is required");
        Objects.requireNonNull(completeness, "completeness is required");
        occurredAt = validateTimestamp(occurredAt, "occurredAt");
        recordedAt = validateTimestamp(recordedAt, "recordedAt");
        if (Instant.parse(recordedAt).isBefore(Instant.parse(occurredAt))) {
            throw new IllegalArgumentException("recordedAt cannot precede occurredAt.");
        }
        summary = requireText(summary, "summary");
        if (summary.length() > 500) throw new IllegalArgumentException("summary must not exceed 500 characters.");
        if (externalReference != null) {
            externalReference = requireText(externalReference, "externalReference");
            if (externalReference.length() > 200) throw new IllegalArgumentException("externalReference must not exceed 200 characters.");
        }
    }

    private static String validateTimestamp(String value, String field) {
        value = requireText(value, field);
        if (!value.endsWith("Z")) throw new IllegalArgumentException(field + " must be a UTC ISO-8601 timestamp.");
        try { Instant.parse(value); }
        catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(field + " must be a valid UTC ISO-8601 timestamp.", exception);
        }
        return value;
    }

    public enum EventType {
        PROFILE_CREATED, PROFILE_UPDATED, TRAINING_ASSIGNED, TRAINING_COMPLETED,
        EVALUATION_RECORDED, CHECK_IN, ATTENDANCE_RECORDED, TASK_CREATED,
        TASK_COMPLETED, MESSAGE_AUTHORIZED, NOTE_RECORDED
    }
}
