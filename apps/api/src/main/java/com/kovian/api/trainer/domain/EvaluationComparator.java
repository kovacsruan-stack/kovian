package com.kovian.api.trainer.domain;

import static com.kovian.api.trainer.domain.DataFact.requireText;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Compares only same-student, same-kind evaluations and never guesses unit conversions. */
public final class EvaluationComparator {
    private EvaluationComparator() {}

    public static Comparison compare(StudentEvaluation previous, StudentEvaluation current) {
        Instant previousAt = validate(previous);
        Instant currentAt = validate(current);
        if (!previous.studentKey().equals(current.studentKey()) || previous.kind() != current.kind()) {
            throw new IllegalArgumentException("Evaluations must belong to the same student and kind.");
        }
        if (previous.evaluationId().equals(current.evaluationId()) || !previousAt.isBefore(currentAt)) {
            throw new IllegalArgumentException("Current evaluation must be distinct and later than previous evaluation.");
        }

        Map<String, Measurement> previousByMetric = new HashMap<>();
        for (Measurement measurement : previous.measurements()) {
            previousByMetric.put(normalize(measurement.metric()), measurement);
        }
        List<MeasurementDelta> deltas = new ArrayList<>();
        List<String> excluded = new ArrayList<>();
        for (Measurement currentMeasurement : current.measurements()) {
            String key = normalize(currentMeasurement.metric());
            Measurement before = previousByMetric.remove(key);
            if (before == null || before.unit() != currentMeasurement.unit()) {
                excluded.add(currentMeasurement.metric());
                continue;
            }
            deltas.add(new MeasurementDelta(currentMeasurement.metric(), before.value().value(),
                currentMeasurement.value().value(),
                currentMeasurement.value().value() - before.value().value(), currentMeasurement.unit()));
        }
        previousByMetric.values().forEach(value -> excluded.add(value.metric()));
        return new Comparison(current.studentKey(), previous.evaluationId(), current.evaluationId(), deltas, excluded);
    }

    private static Instant validate(StudentEvaluation evaluation) {
        Objects.requireNonNull(evaluation, "evaluation is required");
        String id = requireText(evaluation.evaluationId(), "evaluationId");
        requireText(evaluation.studentKey(), "studentKey");
        Objects.requireNonNull(evaluation.kind(), "evaluation kind is required");
        Objects.requireNonNull(evaluation.measurements(), "measurements are required");
        Instant measuredAt;
        try { measuredAt = Instant.parse(requireText(evaluation.measuredAt(), "measuredAt")); }
        catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Evaluation measuredAt must be a valid UTC ISO-8601 timestamp.", exception);
        }
        Set<String> metrics = new HashSet<>();
        for (Measurement measurement : evaluation.measurements()) {
            Objects.requireNonNull(measurement, "measurement must not be null");
            String key = normalize(measurement.metric());
            if (!metrics.add(key)) throw new IllegalArgumentException("Duplicate metric: " + measurement.metric() + ".");
            Objects.requireNonNull(measurement.value(), "measurement value is required");
            if (measurement.value().value() == null || !Double.isFinite(measurement.value().value())) {
                throw new IllegalArgumentException("Measurement values must be finite numbers.");
            }
            Objects.requireNonNull(measurement.unit(), "measurement unit is required");
        }
        return measuredAt;
    }

    private static String normalize(String metric) {
        return requireText(metric, "measurement.metric").toLowerCase(Locale.forLanguageTag("pt-BR"));
    }

    public enum Kind { ONLINE, IN_PERSON, OTHER }
    public enum Unit { KG, CM, PERCENT, COUNT, SECONDS }
    public record Measurement(String metric, DataFact<Double> value, Unit unit) {}
    public record StudentEvaluation(String evaluationId, String studentKey, Kind kind,
                                    String measuredAt, List<Measurement> measurements) {
        public StudentEvaluation { measurements = List.copyOf(measurements); }
    }
    public record MeasurementDelta(String metric, double previous, double current, double delta, Unit unit) {}
    public record Comparison(String studentKey, String previousEvaluationId, String currentEvaluationId,
                             List<MeasurementDelta> measurements, List<String> excludedMetrics) {
        public Comparison {
            measurements = List.copyOf(measurements);
            excludedMetrics = List.copyOf(excludedMetrics);
        }
    }
}
