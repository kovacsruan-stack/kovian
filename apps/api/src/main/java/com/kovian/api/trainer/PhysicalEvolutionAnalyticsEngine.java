package com.kovian.api.trainer;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Deterministic analytics engine for physical evolution, body circumferences,
 * adherence metrics, pain tracking and attention priority scoring.
 *
 * <p>Does not hallucinate or extrapolate data without explicit evidence.
 * All math calculations are purely deterministic and objective-aware.
 */
@Service
public class PhysicalEvolutionAnalyticsEngine {

    public enum AttentionPriority {
        URGENT,
        HIGH,
        MEDIUM,
        NORMAL
    }

    public record PhysicalMetricDelta(
        String metricName,
        BigDecimal currentValue,
        BigDecimal previousValue,
        BigDecimal absoluteDelta,
        BigDecimal percentageDelta,
        String unit,
        String interpretation
    ) {}

    public record EvolutionComparisonResult(
        UUID customerId,
        LocalDate currentPeriodDate,
        LocalDate previousPeriodDate,
        long daysBetween,
        List<PhysicalMetricDelta> metrics,
        BigDecimal averageTrainingAdherence,
        BigDecimal averageNutritionAdherence,
        int averageEnergyLevel,
        boolean painReported,
        String painNotes,
        AttentionPriority priority,
        List<String> attentionReasons
    ) {}

    public record AssessmentSnapshot(
        UUID id,
        LocalDate assessedAt,
        BigDecimal weightKg,
        BigDecimal heightCm,
        BigDecimal bmi,
        BigDecimal waistCm,
        BigDecimal abdomenCm,
        BigDecimal hipCm,
        BigDecimal armRightCm,
        BigDecimal armLeftCm,
        BigDecimal thighRightCm,
        BigDecimal thighLeftCm,
        BigDecimal bodyFatPct,
        BigDecimal muscleMassKg
    ) {}

    public record WellnessSnapshot(
        UUID id,
        LocalDate checkedAt,
        int energyLevel,
        int sleepQuality,
        int trainingAdherencePct,
        int nutritionAdherencePct,
        int sorenessLevel,
        boolean painReported,
        String painNotes,
        String generalNotes
    ) {}

    /**
     * Compares two chronological physical assessments deterministically.
     */
    public EvolutionComparisonResult compareAssessments(
        UUID customerId,
        String customerGoal,
        AssessmentSnapshot current,
        AssessmentSnapshot previous,
        List<WellnessSnapshot> recentWellness
    ) {
        Objects.requireNonNull(customerId, "customerId is required");
        List<PhysicalMetricDelta> metricDeltas = new ArrayList<>();
        List<String> attentionReasons = new ArrayList<>();

        LocalDate currentDate = current != null ? current.assessedAt() : LocalDate.now();
        LocalDate prevDate = previous != null ? previous.assessedAt() : currentDate;
        long daysBetween = ChronoUnit.DAYS.between(prevDate, currentDate);

        // 1. Weight Delta
        if (current != null && current.weightKg() != null && previous != null && previous.weightKg() != null) {
            BigDecimal diff = current.weightKg().subtract(previous.weightKg()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal pct = previous.weightKg().compareTo(BigDecimal.ZERO) > 0
                ? diff.divide(previous.weightKg(), 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).setScale(1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

            String interp = interpretWeightChange(diff, customerGoal);
            metricDeltas.add(new PhysicalMetricDelta("Peso Corporal", current.weightKg(), previous.weightKg(), diff, pct, "kg", interp));
        }

        // 2. Circumferences
        compareCircumference("Cintura", current != null ? current.waistCm() : null, previous != null ? previous.waistCm() : null, metricDeltas);
        compareCircumference("Abdômen", current != null ? current.abdomenCm() : null, previous != null ? previous.abdomenCm() : null, metricDeltas);
        compareCircumference("Quadril", current != null ? current.hipCm() : null, previous != null ? previous.hipCm() : null, metricDeltas);
        compareCircumference("Braço Direito", current != null ? current.armRightCm() : null, previous != null ? previous.armRightCm() : null, metricDeltas);
        compareCircumference("Braço Esquerdo", current != null ? current.armLeftCm() : null, previous != null ? previous.armLeftCm() : null, metricDeltas);
        compareCircumference("Coxa Direita", current != null ? current.thighRightCm() : null, previous != null ? previous.thighRightCm() : null, metricDeltas);
        compareCircumference("Coxa Esquerda", current != null ? current.thighLeftCm() : null, previous != null ? previous.thighLeftCm() : null, metricDeltas);

        // 3. Wellness & Adherence Analytics
        BigDecimal avgTraining = BigDecimal.ZERO;
        BigDecimal avgNutrition = BigDecimal.ZERO;
        int avgEnergy = 3;
        boolean recentPain = false;
        StringBuilder painNotesBuilder = new StringBuilder();

        if (recentWellness != null && !recentWellness.isEmpty()) {
            int totalTraining = 0;
            int totalNutrition = 0;
            int totalEnergy = 0;
            for (WellnessSnapshot w : recentWellness) {
                totalTraining += w.trainingAdherencePct();
                totalNutrition += w.nutritionAdherencePct();
                totalEnergy += w.energyLevel();
                if (w.painReported()) {
                    recentPain = true;
                    if (w.painNotes() != null && !w.painNotes().isBlank()) {
                        if (painNotesBuilder.length() > 0) painNotesBuilder.append("; ");
                        painNotesBuilder.append(w.painNotes().trim());
                    }
                }
            }
            int count = recentWellness.size();
            avgTraining = BigDecimal.valueOf(totalTraining).divide(BigDecimal.valueOf(count), 1, RoundingMode.HALF_UP);
            avgNutrition = BigDecimal.valueOf(totalNutrition).divide(BigDecimal.valueOf(count), 1, RoundingMode.HALF_UP);
            avgEnergy = Math.round((float) totalEnergy / count);
        }

        // 4. Attention Priority Rules
        AttentionPriority priority = AttentionPriority.NORMAL;

        if (recentPain) {
            priority = AttentionPriority.URGENT;
            attentionReasons.add("Relato ativo de dor ou desconforto muscular/articular nas últimas avaliações.");
        }

        if (avgTraining.compareTo(BigDecimal.valueOf(50)) < 0 && recentWellness != null && !recentWellness.isEmpty()) {
            if (priority != AttentionPriority.URGENT) priority = AttentionPriority.HIGH;
            attentionReasons.add("Adesão aos treinos abaixo de 50% no período (" + avgTraining + "%).");
        }

        if (avgEnergy <= 2 && recentWellness != null && !recentWellness.isEmpty()) {
            if (priority != AttentionPriority.URGENT && priority != AttentionPriority.HIGH) priority = AttentionPriority.MEDIUM;
            attentionReasons.add("Nível de energia/disposição reduzido (média " + avgEnergy + "/5).");
        }

        if (daysBetween > 45 && previous != null) {
            if (priority == AttentionPriority.NORMAL) priority = AttentionPriority.MEDIUM;
            attentionReasons.add("Avaliação física completa vencida (intervalo de " + daysBetween + " dias > 45 dias recomendados).");
        }

        return new EvolutionComparisonResult(
            customerId,
            currentDate,
            prevDate,
            daysBetween,
            metricDeltas,
            avgTraining,
            avgNutrition,
            avgEnergy,
            recentPain,
            painNotesBuilder.toString(),
            priority,
            attentionReasons
        );
    }

    private void compareCircumference(String label, BigDecimal current, BigDecimal prev, List<PhysicalMetricDelta> list) {
        if (current != null && prev != null) {
            BigDecimal diff = current.subtract(prev).setScale(1, RoundingMode.HALF_UP);
            BigDecimal pct = prev.compareTo(BigDecimal.ZERO) > 0
                ? diff.divide(prev, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).setScale(1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
            String interp = diff.compareTo(BigDecimal.ZERO) == 0 ? "Estável" : (diff.compareTo(BigDecimal.ZERO) > 0 ? "Aumento de " + diff + " cm" : "Redução de " + diff.abs() + " cm");
            list.add(new PhysicalMetricDelta(label, current, prev, diff, pct, "cm", interp));
        }
    }

    private String interpretWeightChange(BigDecimal diff, String goal) {
        String normalizedGoal = goal != null ? goal.toUpperCase(Locale.ROOT) : "GERAL";
        if (diff.compareTo(BigDecimal.ZERO) == 0) {
            return "Peso estável";
        }
        boolean gained = diff.compareTo(BigDecimal.ZERO) > 0;
        if (normalizedGoal.contains("HIPERTROFIA") || normalizedGoal.contains("MASSA")) {
            return gained ? "Ganho de peso alinhado à meta de hipertrofia" : "Redução de peso; avaliar ingestão calórica";
        }
        if (normalizedGoal.contains("EMAGRECIMENTO") || normalizedGoal.contains("DEFINI")) {
            return gained ? "Aumento ponderal; checar retenção e balanço calórico" : "Redução de peso alinhada à meta de emagrecimento";
        }
        return gained ? "Variação positiva de " + diff + " kg" : "Variação negativa de " + diff.abs() + " kg";
    }
}
