package com.kovian.api.trainer.domain;

import static com.kovian.api.trainer.domain.DataFact.requireText;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;

/**
 * Read-only activity projection. A missing value is unknown, never silently converted to zero.
 */
public record ActivitySnapshot(
    ActivityWindow window,
    DataFact<Integer> completedSessions,
    DataFact<String> lastRecordedSessionDate,
    DataFact.Completeness completeness,
    List<String> limitations
) {
    public ActivitySnapshot {
        Objects.requireNonNull(window, "window is required");
        Objects.requireNonNull(completeness, "completeness is required");
        limitations = List.copyOf(Objects.requireNonNull(limitations, "limitations are required"));
        if (limitations.size() > 20 || limitations.stream().anyMatch(item -> item == null || item.isBlank() || item.length() > 300)) {
            throw new IllegalArgumentException("limitations must contain at most 20 non-empty strings of at most 300 characters.");
        }
        if (completedSessions != null && (completedSessions.value() == null || completedSessions.value() < 0)) {
            throw new IllegalArgumentException("completedSessions must be a non-negative integer.");
        }
        if (lastRecordedSessionDate != null) {
            String date = lastRecordedSessionDate.value();
            if (date != null) {
                try {
                    LocalDate.parse(date);
                } catch (DateTimeParseException exception) {
                    throw new IllegalArgumentException("lastRecordedSessionDate must be null or YYYY-MM-DD.", exception);
                }
            }
        }
    }

    public String describeAbsence() {
        if (completedSessions == null) {
            return "Não há um valor confiável de sessões concluídas no período consultado.";
        }
        if (completedSessions.value() == 0) {
            return "Não foram encontrados registros de sessões concluídas no período consultado. Isso não comprova ausência de atividade fora do MFIT.";
        }
        return "Foram encontrados " + completedSessions.value() + " registros de sessões concluídas no período consultado.";
    }

    public record ActivityWindow(String from, String to) {
        public ActivityWindow {
            from = requireText(from, "window.from");
            to = requireText(to, "window.to");
            try {
                if (Instant.parse(from).isAfter(Instant.parse(to))) {
                    throw new IllegalArgumentException("Activity window must be in ascending order.");
                }
            } catch (DateTimeParseException exception) {
                throw new IllegalArgumentException("Activity window must contain valid ISO-8601 instants.", exception);
            }
        }
    }
}
