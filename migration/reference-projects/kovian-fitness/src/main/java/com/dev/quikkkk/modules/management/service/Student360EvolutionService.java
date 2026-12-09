package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.progress.entity.BodyMeasurement;
import com.dev.quikkkk.modules.progress.entity.Goal;
import com.dev.quikkkk.modules.progress.repository.IBodyMeasurementRepository;
import com.dev.quikkkk.modules.progress.repository.IGoalRepository;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class Student360EvolutionService {
    private final IClientProfileRepository clientRepository;
    private final IBodyMeasurementRepository measurementRepository;
    private final IGoalRepository goalRepository;
    private final Student360PerformanceService performanceService;
    private final Student360AdherenceService adherenceService;

    @Transactional(readOnly = true)
    public EvolutionSummary getSummary(String clientId, int days) {
        ClientProfile client = clientRepository.findWithUserById(clientId)
                .orElseThrow(() -> new BusinessException(CLIENT_PROFILE_NOT_FOUND));
        int safeDays = Math.max(30, Math.min(days, 730));
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime from = now.minusDays(safeDays);

        List<BodyMeasurement> measurements = measurementRepository.findAllBodyMeasurementsByClientId(clientId).stream()
                .filter(m -> m.getMeasurementDate() != null && !m.getMeasurementDate().isBefore(from))
                .sorted(Comparator.comparing(BodyMeasurement::getMeasurementDate))
                .toList();

        List<Goal> goals = goalRepository.findAllByClientId(
                clientId, PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "createdDate").and(Sort.by(Sort.Direction.DESC, "id")))
        ).getContent();

        var performance = performanceService.getSummary(clientId, Math.min(safeDays, 365));
        var adherence = adherenceService.getSummary(clientId, Math.min(safeDays, 365));

        List<GoalEvolution> goalEvolution = goals.stream()
                .map(g -> toGoalEvolution(g, now))
                .toList();

        List<MeasurementChange> changes = changes(measurements);
        List<EvolutionIndicator> indicators = new ArrayList<>();
        if (measurements.size() >= 2) {
            BodyMeasurement first = measurements.get(0);
            BodyMeasurement last = measurements.get(measurements.size() - 1);
            addChangeIndicator(indicators, "WEIGHT", "Peso", first.getWeight(), last.getWeight(), "kg");
            addChangeIndicator(indicators, "BODY_FAT", "Gordura corporal", first.getBodyFatPercentage(), last.getBodyFatPercentage(), "%");
            addChangeIndicator(indicators, "MUSCLE_MASS", "Massa muscular", first.getMuscleMass(), last.getMuscleMass(), "kg");
        }

        double goalProgress = goalEvolution.stream()
                .filter(g -> "ACTIVE".equals(g.status()) || "COMPLETED".equals(g.status()))
                .mapToDouble(g -> g.progressPercentage() == null ? 0.0 : g.progressPercentage().doubleValue())
                .average().orElse(0);

        return new EvolutionSummary(
                clientId, safeDays, from, now,
                measurements.size(),
                measurements.isEmpty() ? null : measurements.get(0).getMeasurementDate(),
                measurements.isEmpty() ? null : measurements.get(measurements.size() - 1).getMeasurementDate(),
                changes, indicators, goalEvolution,
                new PerformanceSnapshot(performance.sessions(), performance.activeDays(), performance.totalVolumeKg(),
                        performance.averageRpe(), performance.averageRir(), performance.trend(),
                        performance.executionTrend()),
                new AdherenceSnapshot(adherence.expectedSessions(), adherence.realizedSessions(),
                        adherence.adherencePercentage(), adherence.inactiveDays()),
                scale(BigDecimal.valueOf(goalProgress))
        );
    }

    private GoalEvolution toGoalEvolution(Goal goal, LocalDateTime now) {
        long daysToTarget = goal.getTargetDate() == null ? -1 : ChronoUnit.DAYS.between(now.toLocalDate(), goal.getTargetDate().toLocalDate());
        boolean atRisk = "ACTIVE".equals(goal.getStatus().name())
                && goal.getTargetDate() != null
                && daysToTarget >= 0 && daysToTarget <= 30
                && (goal.getProgressPercentage() == null || goal.getProgressPercentage() < 75);
        return new GoalEvolution(goal.getId(), goal.getTitle(), goal.getGoalType().name(), goal.getStatus().name(),
                scale(goal.getProgressPercentage() == null ? null : BigDecimal.valueOf(goal.getProgressPercentage())),
                goal.getStartValue(), goal.getCurrentValue(), goal.getTargetValue(),
                goal.getUnit() == null ? null : goal.getUnit().name(), goal.getTargetDate(), daysToTarget, atRisk);
    }

    private List<MeasurementChange> changes(List<BodyMeasurement> measurements) {
        if (measurements.size() < 2) return List.of();
        List<MeasurementChange> result = new ArrayList<>();
        for (int i = 1; i < measurements.size(); i++) {
            BodyMeasurement a = measurements.get(i - 1), b = measurements.get(i);
            result.add(new MeasurementChange(a.getMeasurementDate(), b.getMeasurementDate(),
                    delta(a.getWeight(), b.getWeight()), delta(a.getBodyFatPercentage(), b.getBodyFatPercentage()),
                    delta(a.getMuscleMass(), b.getMuscleMass())));
        }
        return result;
    }

    private void addChangeIndicator(List<EvolutionIndicator> list, String code, String label, Double first, Double last, String unit) {
        if (first == null || last == null) return;
        BigDecimal change = BigDecimal.valueOf(last - first).setScale(2, RoundingMode.HALF_UP);
        BigDecimal pct = first == 0 ? null : change.multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(first), 2, RoundingMode.HALF_UP);
        String trend = change.compareTo(BigDecimal.ZERO) > 0 ? "UP" : change.compareTo(BigDecimal.ZERO) < 0 ? "DOWN" : "STABLE";
        list.add(new EvolutionIndicator(code, label, scale(BigDecimal.valueOf(first)), scale(BigDecimal.valueOf(last)), change, pct, unit, trend));
    }

    private BigDecimal delta(Double a, Double b) {
        return a == null || b == null ? null : scale(BigDecimal.valueOf(b - a));
    }

    private BigDecimal scale(BigDecimal v) { return v == null ? null : v.setScale(2, RoundingMode.HALF_UP); }

    public record EvolutionSummary(
            String clientId, int periodDays, LocalDateTime from, LocalDateTime to,
            int assessments, LocalDateTime firstAssessment, LocalDateTime latestAssessment,
            List<MeasurementChange> changes, List<EvolutionIndicator> indicators,
            List<GoalEvolution> goals, PerformanceSnapshot performance,
            AdherenceSnapshot adherence, BigDecimal averageGoalProgress) {}

    public record MeasurementChange(LocalDateTime from, LocalDateTime to, BigDecimal weightDelta,
                                    BigDecimal bodyFatDelta, BigDecimal muscleMassDelta) {}

    public record EvolutionIndicator(String code, String label, BigDecimal firstValue, BigDecimal latestValue,
                                     BigDecimal absoluteChange, BigDecimal percentageChange, String unit, String trend) {}

    public record GoalEvolution(String id, String title, String type, String status, BigDecimal progressPercentage,
                                 Double startValue, Double currentValue, Double targetValue, String unit,
                                 LocalDateTime targetDate, long daysToTarget, boolean atRisk) {}

    public record PerformanceSnapshot(int sessions, long activeDays, BigDecimal totalVolumeKg,
                                      BigDecimal averageRpe, BigDecimal averageRir, String trend,
                                      Student360PerformanceService.ExecutionTrend executionTrend) {}

    public record AdherenceSnapshot(int expectedSessions, int realizedSessions, BigDecimal adherencePercentage,
                                    long inactiveDays) {}
}
