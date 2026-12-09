package com.kovian.api.trainer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PhysicalEvolutionAnalyticsEngineTest {

    private PhysicalEvolutionAnalyticsEngine engine;

    @BeforeEach
    void setUp() {
        engine = new PhysicalEvolutionAnalyticsEngine();
    }

    @Test
    @DisplayName("Calculates weight delta and circumference changes deterministically")
    void calculatesWeightAndCircumferencesCorrectly() {
        UUID customerId = UUID.randomUUID();
        var current = new PhysicalEvolutionAnalyticsEngine.AssessmentSnapshot(
            UUID.randomUUID(), LocalDate.of(2026, 11, 1),
            BigDecimal.valueOf(82.50), BigDecimal.valueOf(178.0), BigDecimal.valueOf(26.0),
            BigDecimal.valueOf(84.0), BigDecimal.valueOf(86.0), BigDecimal.valueOf(102.0),
            BigDecimal.valueOf(38.0), BigDecimal.valueOf(38.0),
            BigDecimal.valueOf(58.0), BigDecimal.valueOf(58.0),
            BigDecimal.valueOf(18.0), BigDecimal.valueOf(67.5)
        );

        var previous = new PhysicalEvolutionAnalyticsEngine.AssessmentSnapshot(
            UUID.randomUUID(), LocalDate.of(2026, 9, 15),
            BigDecimal.valueOf(85.00), BigDecimal.valueOf(178.0), BigDecimal.valueOf(26.8),
            BigDecimal.valueOf(87.0), BigDecimal.valueOf(89.0), BigDecimal.valueOf(104.0),
            BigDecimal.valueOf(37.5), BigDecimal.valueOf(37.5),
            BigDecimal.valueOf(59.0), BigDecimal.valueOf(59.0),
            BigDecimal.valueOf(20.5), BigDecimal.valueOf(67.0)
        );

        var wellness = List.of(
            new PhysicalEvolutionAnalyticsEngine.WellnessSnapshot(
                UUID.randomUUID(), LocalDate.of(2026, 10, 28), 4, 4, 90, 85, 2, false, null, "Treinos consistentes"
            ),
            new PhysicalEvolutionAnalyticsEngine.WellnessSnapshot(
                UUID.randomUUID(), LocalDate.of(2026, 10, 14), 4, 3, 80, 80, 2, false, null, "Boa recuperação"
            )
        );

        var comparison = engine.compareAssessments(customerId, "EMAGRECIMENTO E DEFINICAO", current, previous, wellness);

        assertNotNull(comparison);
        assertEquals(47, comparison.daysBetween());
        assertFalse(comparison.painReported());
        assertEquals(new BigDecimal("85.0"), comparison.averageTrainingAdherence());

        // Weight delta
        var weightDelta = comparison.metrics().stream()
            .filter(m -> "Peso Corporal".equals(m.metricName()))
            .findFirst().orElseThrow();

        assertEquals(new BigDecimal("-2.50"), weightDelta.absoluteDelta());
        assertTrue(weightDelta.interpretation().contains("emagrecimento"));

        // Waist delta (-3.0 cm)
        var waistDelta = comparison.metrics().stream()
            .filter(m -> "Cintura".equals(m.metricName()))
            .findFirst().orElseThrow();
        assertEquals(new BigDecimal("-3.0"), waistDelta.absoluteDelta());
    }

    @Test
    @DisplayName("Raises URGENT attention priority when pain is reported in recent check-ins")
    void raisesUrgentPriorityOnPainReported() {
        UUID customerId = UUID.randomUUID();
        var current = new PhysicalEvolutionAnalyticsEngine.AssessmentSnapshot(
            UUID.randomUUID(), LocalDate.of(2026, 11, 1),
            BigDecimal.valueOf(70.0), BigDecimal.valueOf(165.0), BigDecimal.valueOf(25.7),
            null, null, null, null, null, null, null, null, null
        );

        var wellness = List.of(
            new PhysicalEvolutionAnalyticsEngine.WellnessSnapshot(
                UUID.randomUUID(), LocalDate.of(2026, 10, 30), 2, 2, 50, 60, 4, true, "Dor lombar aguda ao agachar", "Interrompi treino"
            )
        );

        var comparison = engine.compareAssessments(customerId, "SAUDE GERAL", current, null, wellness);

        assertEquals(PhysicalEvolutionAnalyticsEngine.AttentionPriority.URGENT, comparison.priority());
        assertTrue(comparison.painReported());
        assertTrue(comparison.painNotes().contains("Dor lombar"));
        assertFalse(comparison.attentionReasons().isEmpty());
    }

    @Test
    @DisplayName("Interprets weight change according to hypertrophy goal")
    void interpretsHypertrophyWeightGainPositively() {
        UUID customerId = UUID.randomUUID();
        var current = new PhysicalEvolutionAnalyticsEngine.AssessmentSnapshot(
            UUID.randomUUID(), LocalDate.of(2026, 11, 1),
            BigDecimal.valueOf(76.0), BigDecimal.valueOf(175.0), BigDecimal.valueOf(24.8),
            null, null, null, null, null, null, null, null, null
        );
        var previous = new PhysicalEvolutionAnalyticsEngine.AssessmentSnapshot(
            UUID.randomUUID(), LocalDate.of(2026, 10, 1),
            BigDecimal.valueOf(74.5), BigDecimal.valueOf(175.0), BigDecimal.valueOf(24.3),
            null, null, null, null, null, null, null, null, null
        );

        var comparison = engine.compareAssessments(customerId, "HIPERTROFIA MUSCULAR", current, previous, List.of());
        var weightDelta = comparison.metrics().stream().filter(m -> "Peso Corporal".equals(m.metricName())).findFirst().orElseThrow();

        assertTrue(weightDelta.interpretation().contains("hipertrofia"));
    }
}
