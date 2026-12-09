package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.modules.workout.dto.response.ExercisePerformanceResponse;
import com.dev.quikkkk.modules.workout.dto.response.PerformanceSessionPointResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutLogSetResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPerformanceHistoryResponse;
import com.dev.quikkkk.modules.workout.service.IExercisePerformanceService;
import com.dev.quikkkk.modules.workout.service.IWorkoutLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ExercisePerformanceServiceImpl implements IExercisePerformanceService {
    private final IWorkoutLogService workoutLogService;

    @Override
    @Transactional(readOnly = true)
    public ExercisePerformanceResponse getExercisePerformance(String assignmentId, String exerciseId, int limit) {
        if (limit < 1 || limit > 20) {
            throw new IllegalArgumentException("Performance limit must be between 1 and 20");
        }

        List<WorkoutPerformanceHistoryResponse> history =
                workoutLogService.getPerformanceHistory(assignmentId, exerciseId, limit);

        if (history.isEmpty()) {
            return ExercisePerformanceResponse.builder()
                    .assignmentId(assignmentId).exerciseId(exerciseId)
                    .sessionsAnalyzed(0).setsAnalyzed(0).repsAnalyzed(0)
                    .sessions(List.of()).performanceTrend("INSUFFICIENT_DATA").build();
        }

        List<SessionMetrics> metrics = history.stream()
                .map(this::toMetrics)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(SessionMetrics::date))
                .toList();

        if (metrics.isEmpty()) {
            return ExercisePerformanceResponse.builder()
                    .assignmentId(assignmentId).exerciseId(exerciseId)
                    .exerciseName(history.get(0).getLog().getExercise().getName())
                    .sessionsAnalyzed(0).setsAnalyzed(0).repsAnalyzed(0)
                    .sessions(List.of()).performanceTrend("INSUFFICIENT_DATA").build();
        }

        SessionMetrics latest = metrics.get(metrics.size() - 1);
        SessionMetrics previous = metrics.size() > 1 ? metrics.get(metrics.size() - 2) : null;
        BigDecimal totalVolume = metrics.stream().map(SessionMetrics::volumeKg).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return ExercisePerformanceResponse.builder()
                .assignmentId(assignmentId).exerciseId(exerciseId)
                .exerciseName(history.get(0).getLog().getExercise().getName())
                .sessionsAnalyzed(metrics.size())
                .setsAnalyzed(metrics.stream().mapToInt(SessionMetrics::sets).sum())
                .repsAnalyzed(metrics.stream().mapToInt(SessionMetrics::reps).sum())
                .totalVolumeKg(scale(totalVolume))
                .averageLoadKg(average(metrics.stream().map(SessionMetrics::averageLoadKg).filter(Objects::nonNull).toList()))
                .averageRpe(average(metrics.stream().map(SessionMetrics::averageRpe).filter(Objects::nonNull).toList()))
                .averageRir(average(metrics.stream().map(SessionMetrics::averageRir).filter(Objects::nonNull).toList()))
                .bestLoadKg(max(metrics.stream().map(SessionMetrics::bestLoadKg).filter(Objects::nonNull).toList()))
                .bestReps(metrics.stream().map(SessionMetrics::bestReps).filter(Objects::nonNull).max(Integer::compareTo).orElse(null))
                .bestVolumeKg(max(metrics.stream().map(SessionMetrics::volumeKg).filter(Objects::nonNull).toList()))
                .bestEstimatedOneRepMaxKg(max(metrics.stream().map(SessionMetrics::estimatedOneRepMaxKg).filter(Objects::nonNull).toList()))
                .latestVolumeKg(latest.volumeKg())
                .previousVolumeKg(previous == null ? null : previous.volumeKg())
                .loadChangePercent(change(previous == null ? null : previous.averageLoadKg(), latest.averageLoadKg()))
                .volumeChangePercent(change(previous == null ? null : previous.volumeKg(), latest.volumeKg()))
                .performanceTrend(resolveTrend(previous, latest))
                .sessions(metrics.stream().map(this::toResponse).toList())
                .build();
    }

    private SessionMetrics toMetrics(WorkoutPerformanceHistoryResponse history) {
        List<WorkoutLogSetResponse> sets = history.getSets();
        if (sets == null || sets.isEmpty()) return null;
        List<BigDecimal> loads = sets.stream().map(WorkoutLogSetResponse::getWeightUsed).filter(Objects::nonNull).toList();
        List<Integer> reps = sets.stream().map(WorkoutLogSetResponse::getRepsCompleted).filter(Objects::nonNull).toList();
        List<BigDecimal> rpes = sets.stream().map(WorkoutLogSetResponse::getRpe).filter(Objects::nonNull).toList();
        List<Integer> rirs = sets.stream().map(WorkoutLogSetResponse::getRir).filter(Objects::nonNull).toList();

        BigDecimal volume = sets.stream()
                .filter(s -> s.getWeightUsed() != null && s.getRepsCompleted() != null)
                .map(s -> s.getWeightUsed().multiply(BigDecimal.valueOf(s.getRepsCompleted())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal bestOneRepMax = sets.stream()
                .filter(s -> s.getWeightUsed() != null && s.getRepsCompleted() != null && s.getWeightUsed().signum() > 0)
                .map(s -> s.getWeightUsed().multiply(BigDecimal.ONE.add(
                        BigDecimal.valueOf(s.getRepsCompleted()).divide(BigDecimal.valueOf(30), 4, RoundingMode.HALF_UP))))
                .max(BigDecimal::compareTo).orElse(null);

        return new SessionMetrics(
                history.getLog().getWorkoutDate(), sets.size(),
                reps.stream().mapToInt(Integer::intValue).sum(),
                average(loads), average(rpes), averageIntegers(rirs),
                loads.stream().max(BigDecimal::compareTo).orElse(null),
                reps.stream().max(Integer::compareTo).orElse(null),
                volume.signum() == 0 ? null : scale(volume),
                bestOneRepMax == null ? null : scale(bestOneRepMax)
        );
    }

    private PerformanceSessionPointResponse toResponse(SessionMetrics m) {
        return PerformanceSessionPointResponse.builder()
                .date(m.date()).sets(m.sets()).reps(m.reps()).volumeKg(m.volumeKg())
                .averageLoadKg(scale(m.averageLoadKg())).averageRpe(scale(m.averageRpe()))
                .averageRir(scale(m.averageRir())).estimatedOneRepMaxKg(scale(m.estimatedOneRepMaxKg()))
                .build();
    }

    private BigDecimal average(List<BigDecimal> values) {
        if (values.isEmpty()) return null;
        return scale(values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP));
    }

    private BigDecimal averageIntegers(List<Integer> values) {
        if (values.isEmpty()) return null;
        return scale(BigDecimal.valueOf(values.stream().mapToInt(Integer::intValue).average().orElse(0)));
    }

    private BigDecimal max(List<BigDecimal> values) {
        return values.stream().max(BigDecimal::compareTo).map(this::scale).orElse(null);
    }

    private BigDecimal change(BigDecimal previous, BigDecimal latest) {
        if (previous == null || latest == null || previous.signum() == 0) return null;
        return scale(latest.subtract(previous).divide(previous.abs(), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100)));
    }

    private String resolveTrend(SessionMetrics previous, SessionMetrics latest) {
        if (previous == null) return "INSUFFICIENT_DATA";
        BigDecimal volumeChange = change(previous.volumeKg(), latest.volumeKg());
        BigDecimal loadChange = change(previous.averageLoadKg(), latest.averageLoadKg());
        BigDecimal signal = loadChange != null ? loadChange : volumeChange;
        if (signal == null) return "INSUFFICIENT_DATA";
        if (signal.compareTo(BigDecimal.valueOf(2)) > 0) return "UP";
        if (signal.compareTo(BigDecimal.valueOf(-2)) < 0) return "DOWN";
        return "STABLE";
    }

    private BigDecimal scale(BigDecimal value) { return value == null ? null : value.setScale(2, RoundingMode.HALF_UP); }
    private record SessionMetrics(LocalDateTime date, int sets, int reps, BigDecimal averageLoadKg,
                                  BigDecimal averageRpe, BigDecimal averageRir, BigDecimal bestLoadKg,
                                  Integer bestReps, BigDecimal volumeKg, BigDecimal estimatedOneRepMaxKg) {}
}