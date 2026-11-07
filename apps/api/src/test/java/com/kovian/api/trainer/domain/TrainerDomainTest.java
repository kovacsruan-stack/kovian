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

    @Test
    void trainingLoadUsesUtcWeeksAndExcludesInvalidRecords() {
        var analysis = TrainingLoadAnalyzer.analyze(List.of(
            new TrainingLoadAnalyzer.SessionLoadRecord("s1", "student-1", "2026-11-02T10:00:00Z", 60, 7),
            new TrainingLoadAnalyzer.SessionLoadRecord("s2", "student-1", "2026-11-04T10:00:00Z", 45, 6),
            new TrainingLoadAnalyzer.SessionLoadRecord("s3", "student-1", "invalid", 30, 5)
        ));
        assertEquals("student-1", analysis.studentKey());
        assertEquals(1, analysis.weeks().size());
        assertEquals(java.time.LocalDate.parse("2026-11-02"), analysis.weeks().getFirst().weekStart());
        assertEquals(690.0, analysis.weeks().getFirst().totalLoad());
        assertEquals(1, analysis.excludedRecords().size());
        assertEquals("invalid_completed_at", analysis.excludedRecords().getFirst().reason());
        assertEquals("DESCRIPTIVE_ONLY", analysis.weeks().getFirst().interpretation());
    }

    @Test
    void trainingLoadRejectsMixedStudentsAndDuplicateSessions() {
        assertThrows(IllegalArgumentException.class, () -> TrainingLoadAnalyzer.analyze(List.of(
            new TrainingLoadAnalyzer.SessionLoadRecord("s1", "a", "2026-11-02T10:00:00Z", 30, 5),
            new TrainingLoadAnalyzer.SessionLoadRecord("s2", "b", "2026-11-03T10:00:00Z", 30, 5)
        )));
        assertThrows(IllegalArgumentException.class, () -> TrainingLoadAnalyzer.analyze(List.of(
            new TrainingLoadAnalyzer.SessionLoadRecord("s1", "a", "2026-11-02T10:00:00Z", 30, 5),
            new TrainingLoadAnalyzer.SessionLoadRecord("s1", "a", "2026-11-03T10:00:00Z", 30, 5)
        )));
    }

    @Test
    void evaluationComparisonExcludesMetricsWithDifferentUnits() {
        var previous = new EvaluationComparator.StudentEvaluation("e1", "student-1",
            EvaluationComparator.Kind.IN_PERSON, "2026-01-01T00:00:00Z", List.of(
                new EvaluationComparator.Measurement("Peso", new DataFact<>(80.0, DataFact.Source.TRAINER_REPORT,
                    DataFact.Confidence.OBSERVED, "2026-01-01T00:00:00Z", DataFact.Completeness.COMPLETE), EvaluationComparator.Unit.KG)
            ));
        var current = new EvaluationComparator.StudentEvaluation("e2", "student-1",
            EvaluationComparator.Kind.IN_PERSON, "2026-02-01T00:00:00Z", List.of(
                new EvaluationComparator.Measurement("peso", new DataFact<>(79.0, DataFact.Source.TRAINER_REPORT,
                    DataFact.Confidence.OBSERVED, "2026-02-01T00:00:00Z", DataFact.Completeness.COMPLETE), EvaluationComparator.Unit.KG),
                new EvaluationComparator.Measurement("Altura", new DataFact<>(180.0, DataFact.Source.TRAINER_REPORT,
                    DataFact.Confidence.OBSERVED, "2026-02-01T00:00:00Z", DataFact.Completeness.COMPLETE), EvaluationComparator.Unit.CM)
            ));
        var comparison = EvaluationComparator.compare(previous, current);
        assertEquals(1, comparison.measurements().size());
        assertEquals(-1.0, comparison.measurements().getFirst().delta());
        assertEquals(List.of("Altura"), comparison.excludedMetrics());
    }

}
