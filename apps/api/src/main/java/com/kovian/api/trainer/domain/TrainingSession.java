package com.kovian.api.trainer.domain;

import static com.kovian.api.trainer.domain.DataFact.requireText;

import java.util.List;
import java.util.Objects;

/** Deterministic publication gate; it does not diagnose or decide clinical suitability. */
public record TrainingSession(
    Audience audience,
    Modality modality,
    List<ExercisePrescription> exercises,
    boolean supervised,
    ReviewStatus safetyReview,
    boolean unresolvedPainOrRestrictionReport
) {
    public TrainingSession {
        Objects.requireNonNull(audience, "audience is required");
        Objects.requireNonNull(modality, "modality is required");
        Objects.requireNonNull(safetyReview, "safetyReview is required");
        exercises = List.copyOf(Objects.requireNonNull(exercises, "exercises are required"));
        if (exercises.isEmpty()) {
            throw new IllegalArgumentException("A training session must contain at least one exercise.");
        }
        if (audience == Audience.KIDS && !supervised) {
            throw new IllegalArgumentException("Kids sessions must be supervised.");
        }
        if (unresolvedPainOrRestrictionReport && safetyReview != ReviewStatus.REVIEWED) {
            throw new ApprovalRequiredException("A reported pain, injury or restriction requires trainer review before publication.");
        }
        if (audience == Audience.KIDS && safetyReview == ReviewStatus.PENDING) {
            throw new ApprovalRequiredException("Kids session requires completion of its safety review.");
        }
    }

    public enum Audience { ADULT, KIDS }
    public enum Modality { STRENGTH, FUNCTIONAL, MOBILITY, CONDITIONING }
    public enum ReviewStatus { NOT_REQUIRED, PENDING, REVIEWED }

    public record ExercisePrescription(
        String exerciseName,
        int sets,
        Integer repetitions,
        Integer durationSeconds,
        Double perceivedExertion,
        int restSeconds,
        String notes
    ) {
        public ExercisePrescription {
            exerciseName = requireText(exerciseName, "exerciseName");
            if (sets < 1 || sets > 20) throw new IllegalArgumentException("sets must be between 1 and 20.");
            if (repetitions != null && (repetitions < 1 || repetitions > 100)) throw new IllegalArgumentException("repetitions must be between 1 and 100.");
            if (durationSeconds != null && (durationSeconds < 1 || durationSeconds > 7200)) throw new IllegalArgumentException("durationSeconds must be between 1 and 7200.");
            if (repetitions == null && durationSeconds == null) throw new IllegalArgumentException("Each exercise requires repetitions or durationSeconds.");
            if (perceivedExertion != null && (!Double.isFinite(perceivedExertion) || perceivedExertion < 1 || perceivedExertion > 10)) {
                throw new IllegalArgumentException("perceivedExertion must be between 1 and 10.");
            }
            if (restSeconds < 0 || restSeconds > 3600) throw new IllegalArgumentException("restSeconds must be between 0 and 3600.");
            if (notes != null && notes.length() > 1000) throw new IllegalArgumentException("notes must not exceed 1000 characters.");
        }
    }

    public static final class ApprovalRequiredException extends IllegalStateException {
        public ApprovalRequiredException(String message) { super(message); }
    }
}
