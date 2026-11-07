package com.kovian.api.trainer.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TrainerDomainTest {
    @Test
    void studentReferenceNormalizesNameAndRejectsInvalidValues() {
        var student = new StudentReference("  Ana Silva  ", StudentReference.Status.ACTIVE, StudentReference.Provider.MFIT);
        assertEquals("Ana Silva", student.displayName());
        assertThrows(IllegalArgumentException.class, () ->
            new StudentReference(" ".repeat(3), StudentReference.Status.ACTIVE, StudentReference.Provider.MFIT));
    }

    @Test
    void activitySnapshotKeepsUnknownDifferentFromZero() {
        var window = new ActivitySnapshot.ActivityWindow("2026-01-01T00:00:00Z", "2026-01-31T23:59:59Z");
        var unknown = new ActivitySnapshot(window, null, null, DataFact.Completeness.UNKNOWN, List.of());
        assertTrue(unknown.describeAbsence().contains("Não há um valor confiável"));

        var zero = new DataFact<>(0, DataFact.Source.MFIT_MCP, DataFact.Confidence.OBSERVED,
            "2026-02-01T00:00:00Z", DataFact.Completeness.COMPLETE);
        var noRecords = new ActivitySnapshot(window, zero, null, DataFact.Completeness.COMPLETE, List.of());
        assertTrue(noRecords.describeAbsence().contains("não comprova ausência"));
    }

    @Test
    void activityWindowRejectsReversedOrInvalidRange() {
        assertThrows(IllegalArgumentException.class, () ->
            new ActivitySnapshot.ActivityWindow("2026-02-01T00:00:00Z", "2026-01-01T00:00:00Z"));
        assertThrows(IllegalArgumentException.class, () ->
            new ActivitySnapshot.ActivityWindow("not-a-date", "2026-01-01T00:00:00Z"));
    }

    @Test
    void activitySnapshotRejectsNegativeCountsAndInvalidLimitations() {
        var window = new ActivitySnapshot.ActivityWindow("2026-01-01T00:00:00Z", "2026-01-31T23:59:59Z");
        var negative = new DataFact<>(-1, DataFact.Source.MFIT_MCP, DataFact.Confidence.OBSERVED,
            "2026-02-01T00:00:00Z", DataFact.Completeness.COMPLETE);
        assertThrows(IllegalArgumentException.class, () ->
            new ActivitySnapshot(window, negative, null, DataFact.Completeness.COMPLETE, List.of()));
        assertThrows(IllegalArgumentException.class, () ->
            new ActivitySnapshot(window, null, null, DataFact.Completeness.UNKNOWN, List.of(" ")));
    }

    @Test
    void kidsSessionRequiresSupervisionAndCompletedSafetyReview() {
        var exercise = new TrainingSession.ExercisePrescription("Agachamento", 3, 12, null, 6.0, 60, null);
        assertThrows(IllegalArgumentException.class, () ->
            new TrainingSession(TrainingSession.Audience.KIDS, TrainingSession.Modality.FUNCTIONAL,
                List.of(exercise), false, TrainingSession.ReviewStatus.REVIEWED, false));
        assertThrows(TrainingSession.ApprovalRequiredException.class, () ->
            new TrainingSession(TrainingSession.Audience.KIDS, TrainingSession.Modality.FUNCTIONAL,
                List.of(exercise), true, TrainingSession.ReviewStatus.PENDING, false));
    }

    @Test
    void sessionWithUnresolvedPainRequiresTrainerReview() {
        var exercise = new TrainingSession.ExercisePrescription("Mobilidade", 2, null, 30, null, 30, null);
        assertThrows(TrainingSession.ApprovalRequiredException.class, () ->
            new TrainingSession(TrainingSession.Audience.ADULT, TrainingSession.Modality.MOBILITY,
                List.of(exercise), true, TrainingSession.ReviewStatus.PENDING, true));
    }

    @Test
    void exercisePrescriptionRequiresDoseAndBounds() {
        assertThrows(IllegalArgumentException.class, () ->
            new TrainingSession.ExercisePrescription("Supino", 3, null, null, null, 60, null));
        assertThrows(IllegalArgumentException.class, () ->
            new TrainingSession.ExercisePrescription("Supino", 21, 10, null, null, 60, null));
    }
    @Test
    void profileCompletenessExcludesNotApplicableButKeepsNotAssessedIncomplete() {
        var fields = List.of(
            new ProfileCompleteness.ProfileField("weight", "Peso", ProfileCompleteness.Status.PRESENT, List.of("progress")),
            new ProfileCompleteness.ProfileField("height", "Altura", ProfileCompleteness.Status.NOT_ASSESSED, List.of("progress")),
            new ProfileCompleteness.ProfileField("medical_notes", "Observações", ProfileCompleteness.Status.NOT_APPLICABLE, List.of())
        );
        var result = ProfileCompleteness.assess(fields);
        assertEquals(2, result.total());
        assertEquals(1, result.notAssessed());
        assertEquals(1, result.notApplicable());
        assertEquals(50, result.percentage());
    }

    @Test
    void profileCompletenessRejectsDuplicateKeysIgnoringCase() {
        assertThrows(IllegalArgumentException.class, () -> ProfileCompleteness.assess(List.of(
            new ProfileCompleteness.ProfileField("Weight", "Peso", ProfileCompleteness.Status.PRESENT, List.of()),
            new ProfileCompleteness.ProfileField("weight", "Peso 2", ProfileCompleteness.Status.MISSING, List.of())
        )));
    }

    @Test
    void historyEventRejectsInvalidChronology() {
        assertThrows(IllegalArgumentException.class, () -> new StudentHistoryEvent(
            java.util.UUID.randomUUID(), java.util.UUID.randomUUID(), java.util.UUID.randomUUID(),
            StudentHistoryEvent.EventType.TRAINING_COMPLETED,
            "2026-01-02T00:00:00Z", "2026-01-01T00:00:00Z",
            DataFact.Source.MFIT_MCP, DataFact.Confidence.OBSERVED,
            DataFact.Completeness.COMPLETE, "Treino concluído", null, null
        ));
    }

    @Test
    void profileWithOnlyNotApplicableFieldsHasNoPercentage() {
        var result = ProfileCompleteness.assess(List.of(
            new ProfileCompleteness.ProfileField("optional", "Opcional", ProfileCompleteness.Status.NOT_APPLICABLE, List.of())
        ));
        assertEquals(0, result.total());
        assertEquals(null, result.percentage());
    }

    @Test
    void activitySnapshotRejectsInvalidLastSessionDate() {
        var window = new ActivitySnapshot.ActivityWindow("2026-01-01T00:00:00Z", "2026-01-31T23:59:59Z");
        var invalidDate = new DataFact<>("2026-02-30", DataFact.Source.MFIT_MCP, DataFact.Confidence.OBSERVED,
            "2026-02-01T00:00:00Z", DataFact.Completeness.COMPLETE);
        assertThrows(IllegalArgumentException.class, () ->
            new ActivitySnapshot(window, null, invalidDate, DataFact.Completeness.COMPLETE, List.of()));
    }

}
