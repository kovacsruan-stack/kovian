package com.dev.quikkkk.modules.assessment.dto;
import java.time.LocalDateTime;
public record FitnessAssessmentComparisonResponse(
 String clientId, LocalDateTime previousDate, LocalDateTime currentDate,
 Metric weightKg, Metric bodyFatPercentage, Metric muscleMassKg,
 Metric flexibilityScore, Metric resistanceScore, Metric strengthScore,
 Double previousBmi, Double currentBmi
){ public record Metric(Double previous,Double current,Double delta){} }