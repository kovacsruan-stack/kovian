package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.workout.dto.request.ProgressionAnalysisRequest;
import com.dev.quikkkk.modules.workout.dto.response.ProgressionAnalysisResponse;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutLog;
import com.dev.quikkkk.modules.workout.entity.WorkoutLogSet;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import com.dev.quikkkk.modules.workout.enums.ProgressionStrategy;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogSetRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanExerciseRepository;
import com.dev.quikkkk.modules.workout.service.IProgressionAnalysisService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_FORBIDDEN;

@Service
@RequiredArgsConstructor
public class ProgressionAnalysisServiceImpl implements IProgressionAnalysisService {
    private static final int DEFAULT_SESSIONS_LIMIT = 5;
    private static final BigDecimal DEFAULT_LOAD_STEP_KG = new BigDecimal("2.50");
    private static final BigDecimal RPE_TOLERANCE = new BigDecimal("0.50");
    private static final double MOVEMENT_MIN_CONFIDENCE = 0.75;
    private static final double MOVEMENT_MIN_VALID_SAMPLE_RATIO = 0.80;
    private static final int MOVEMENT_MIN_REPETITIONS = 2;
    private static final double MOVEMENT_MAX_ASYMMETRY_PERCENT = 15.0;

    private final IWorkoutPlanExerciseRepository planExerciseRepository;
    private final IClientWorkoutPlanRepository assignmentRepository;
    private final IWorkoutLogRepository workoutLogRepository;
    private final IWorkoutLogSetRepository logSetRepository;

    @Override
    @Transactional(readOnly = true)
    public ProgressionAnalysisResponse analyze(ProgressionAnalysisRequest request) {
        WorkoutPlanExercise prescription = planExerciseRepository.findById(request.getWorkoutPlanExerciseId())
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_FORBIDDEN));
        ClientWorkoutPlan assignment = assignmentRepository.findById(request.getAssignmentId())
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_FORBIDDEN));

        validateAccess(prescription, assignment);

        ProgressionStrategy strategy = prescription.getProgressionStrategy() == null
                ? ProgressionStrategy.NONE
                : prescription.getProgressionStrategy();
        int limit = request.getSessionsLimit() == null ? DEFAULT_SESSIONS_LIMIT : Math.min(request.getSessionsLimit(), 20);

        List<WorkoutLog> logs = workoutLogRepository.findRecentExecutionHistory(
                assignment.getId(), prescription.getId(), prescription.getExercise().getId(), PageRequest.of(0, limit)).getContent();
        List<String> logIds = logs.stream().map(WorkoutLog::getId).toList();
        Map<String, List<WorkoutLogSet>> setsByLog = logIds.isEmpty()
                ? Map.of()
                : logSetRepository.findByWorkoutLogIdInOrderByWorkoutLogIdAscSetNumberAsc(logIds)
                        .stream()
                        .collect(Collectors.groupingBy(
                                set -> set.getWorkoutLog().getId(),
                                LinkedHashMap::new,
                                Collectors.toList()));

        List<SessionMetrics> sessions = logs.stream()
                .map(log -> setsByLog.getOrDefault(log.getId(), List.of()))
                .filter(sets -> !sets.isEmpty())
                .map(this::toMetrics)
                .toList();

        if (sessions.isEmpty()) {
            return baseResponse(prescription, assignment, strategy, 0, 0)
                    .eligible(false)
                    .action("NO_DATA")
                    .reason("Ainda não existem séries registradas para este exercício nesta atribuição.")
                    .build();
        }

        SessionMetrics latest = sessions.get(0);
        int setsAnalyzed = sessions.stream().mapToInt(SessionMetrics::sets).sum();
        Recommendation recommendation = movementEvidenceGate(logs.get(0));
        if (recommendation.eligible) {
            recommendation = recommend(prescription, latest);
        }

        return baseResponse(prescription, assignment, strategy, sessions.size(), setsAnalyzed)
                .eligible(recommendation.eligible)
                .latestAverageLoadKg(latest.averageLoadKg)
                .latestAverageReps(latest.averageReps)
                .latestAverageRpe(latest.averageRpe)
                .latestAverageRir(latest.averageRir)
                .oldestAverageLoadKg(sessions.get(sessions.size() - 1).averageLoadKg)
                .oldestAverageReps(sessions.get(sessions.size() - 1).averageReps)
                .latestVolumeKg(latest.volumeKg)
                .oldestVolumeKg(sessions.get(sessions.size() - 1).volumeKg)
                .loadChangePercent(calculateChangePercent(sessions.get(sessions.size() - 1).averageLoadKg, latest.averageLoadKg))
                .volumeChangePercent(calculateChangePercent(sessions.get(sessions.size() - 1).volumeKg, latest.volumeKg))
                .performanceTrend(resolveTrend(sessions.get(sessions.size() - 1), latest))
                .suggestedLoadKg(recommendation.suggestedLoadKg)
                .suggestedReps(recommendation.suggestedReps)
                .action(recommendation.action)
                .reason(recommendation.reason)
                .build();
    }

    private void validateAccess(WorkoutPlanExercise prescription, ClientWorkoutPlan assignment) {
        if (!prescription.getWorkoutPlan().getId().equals(assignment.getWorkoutPlan().getId())) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }
        if (!SecurityUtils.isAdmin()
                && !prescription.getWorkoutPlan().getTrainer().getUser().getId().equals(SecurityUtils.getCurrentUserId())) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }
    }

    private Recommendation movementEvidenceGate(WorkoutLog latestLog) {
        if (latestLog.getMovementEvidence() == null) {
            return Recommendation.eligible("MOVEMENT_EVIDENCE_NOT_REQUIRED", "Não existe evidência de movimento estruturada nesta sessão; a progressão segue os sinais tradicionais.");
        }
        var evidence = latestLog.getMovementEvidence();
        if (evidence.getValidSampleRatio() == null || evidence.getValidSampleRatio() < MOVEMENT_MIN_VALID_SAMPLE_RATIO) {
            return Recommendation.ineligible("MOVEMENT_LOW_SAMPLE_QUALITY", "A evidência de movimento recente tem qualidade de amostra insuficiente.");
        }
        if (evidence.getConfidence() == null || evidence.getConfidence() < MOVEMENT_MIN_CONFIDENCE
                || "LOW".equals(evidence.getQuality()) || "FAIR".equals(evidence.getQuality())) {
            return Recommendation.ineligible("MOVEMENT_LOW_CONFIDENCE", "A confiança da evidência de movimento recente está abaixo do mínimo seguro.");
        }
        if (evidence.getRepetitions() == null || evidence.getRepetitions() < MOVEMENT_MIN_REPETITIONS) {
            return Recommendation.ineligible("MOVEMENT_INSUFFICIENT_REPETITIONS", "A evidência de movimento recente não contém repetições suficientes.");
        }
        if (evidence.getRomDegrees() == null) {
            return Recommendation.ineligible("MOVEMENT_MISSING_ROM", "A amplitude de movimento não está disponível na evidência recente.");
        }
        if (evidence.getAsymmetryPercent() != null && evidence.getAsymmetryPercent() > MOVEMENT_MAX_ASYMMETRY_PERCENT) {
            return Recommendation.ineligible("MOVEMENT_EXCESSIVE_ASYMMETRY", "A assimetria da evidência recente excede o limite de progressão.");
        }
        return Recommendation.eligible("MOVEMENT_EVIDENCE_ACCEPTED", "A evidência de movimento recente atende aos gates determinísticos de progressão.");
    }

    private Recommendation recommend(WorkoutPlanExercise prescription, SessionMetrics latest) {
        Integer minReps = prescription.getMinReps() != null ? prescription.getMinReps() : prescription.getReps();
        Integer maxReps = prescription.getMaxReps() != null ? prescription.getMaxReps() : prescription.getReps();
        ProgressionStrategy strategy = prescription.getProgressionStrategy();
        BigDecimal baseLoad = firstNonNull(prescription.getTargetLoadKg(), latest.averageLoadKg);
        BigDecimal step = firstNonNull(prescription.getProgressionValue(), DEFAULT_LOAD_STEP_KG);

        if (maxReps == null && strategy != ProgressionStrategy.PERCENT_LOAD) {
            return Recommendation.ineligible("SEM_FAIXA_DE_REPS", "A prescrição não possui repetição alvo suficiente para analisar progressão por desempenho.");
        }

        if (strategy != ProgressionStrategy.PERCENT_LOAD && latest.averageReps == null) {
            return Recommendation.ineligible("NO_REPS_DATA", "Não existem repetições executadas suficientes para analisar esta progressão.");
        }

        boolean reachedMax = maxReps != null && latest.averageReps.compareTo(BigDecimal.valueOf(maxReps)) >= 0;
        boolean belowMax = maxReps != null && latest.averageReps.compareTo(BigDecimal.valueOf(maxReps)) < 0;
        boolean belowMin = minReps != null && latest.averageReps.compareTo(BigDecimal.valueOf(minReps)) < 0;

        return switch (strategy) {
            case NONE -> Recommendation.ineligible("NO_STRATEGY", "A estratégia de progressão está definida como NONE.");
            case ADD_LOAD -> reachedMax && baseLoad != null
                    ? Recommendation.load(baseLoad.add(step), "INCREASE_LOAD", "O desempenho recente atingiu a faixa superior de repetições.")
                    : Recommendation.ineligible("HOLD", belowMin ? "O desempenho recente ainda está abaixo da faixa mínima." : "Ainda não há evidência suficiente para aumentar a carga.");
            case ADD_REPS -> belowMax
                    ? Recommendation.reps(latest.averageReps.setScale(0, RoundingMode.FLOOR).intValue() + 1, "INCREASE_REPS", "A sessão recente ficou abaixo do limite superior de repetições.")
                    : Recommendation.ineligible("HOLD", "O limite superior de repetições já foi atingido.");
            case DOUBLE_PROGRESSION -> reachedMax && baseLoad != null
                    ? Recommendation.load(baseLoad.add(step), "INCREASE_LOAD", "A faixa superior foi atingida; a dupla progressão pode avançar a carga.")
                    : belowMax
                    ? Recommendation.reps(latest.averageReps.setScale(0, RoundingMode.FLOOR).intValue() + 1, "INCREASE_REPS", "A carga permanece e a progressão pode ocorrer por repetições.")
                    : Recommendation.ineligible("HOLD", "Não há margem clara de progressão nesta sessão.");
            case PERCENT_LOAD -> baseLoad != null
                    ? Recommendation.load(baseLoad.multiply(BigDecimal.ONE.add(step.divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP))).setScale(2, RoundingMode.HALF_UP), "INCREASE_LOAD_PERCENT", "A estratégia percentual foi aplicada sobre a carga de referência.")
                    : Recommendation.ineligible("NO_BASE_LOAD", "Não existe carga de referência para calcular a progressão percentual.");
            case RPE_AUTOREGULATION -> autoregulate(prescription, latest, baseLoad, step, reachedMax);
        };
    }

    private Recommendation autoregulate(WorkoutPlanExercise prescription, SessionMetrics latest,
                                        BigDecimal baseLoad, BigDecimal step, boolean reachedMax) {
        if (latest.averageRpe == null || prescription.getTargetRpe() == null) {
            return Recommendation.ineligible("NO_RPE_DATA", "A autoregulação por RPE exige RPE executado e RPE alvo.");
        }
        if (latest.averageRpe.compareTo(prescription.getTargetRpe().subtract(RPE_TOLERANCE)) <= 0
                && reachedMax && baseLoad != null) {
            return Recommendation.load(baseLoad.add(step), "INCREASE_LOAD", "O RPE recente ficou abaixo ou próximo do alvo e a faixa de repetições foi atingida.");
        }
        if (latest.averageRpe.compareTo(prescription.getTargetRpe().add(RPE_TOLERANCE)) > 0) {
            return Recommendation.ineligible("REVIEW_LOAD", "O RPE recente ficou acima do alvo; revisar a carga antes de progredir.");
        }
        return Recommendation.ineligible("HOLD", "O RPE recente está dentro da tolerância configurada.");
    }

    private SessionMetrics toMetrics(List<WorkoutLogSet> sets) {
        BigDecimal reps = averageIntegers(sets.stream().map(WorkoutLogSet::getRepsCompleted).filter(Objects::nonNull).toList());
        BigDecimal load = averageDecimals(sets.stream().map(WorkoutLogSet::getWeightUsed).filter(Objects::nonNull).toList());
        BigDecimal rpe = averageDecimals(sets.stream().map(WorkoutLogSet::getRpe).filter(Objects::nonNull).toList());
        BigDecimal rir = averageIntegers(sets.stream().map(WorkoutLogSet::getRir).filter(Objects::nonNull).toList());
        BigDecimal volume = sets.stream()
                .filter(set -> set.getRepsCompleted() != null && set.getWeightUsed() != null)
                .map(set -> set.getWeightUsed().multiply(BigDecimal.valueOf(set.getRepsCompleted())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        if (volume.compareTo(BigDecimal.ZERO) == 0) volume = null;
        return new SessionMetrics(sets.size(), reps, load, rpe, rir, volume);
    }

    private ProgressionAnalysisResponse.ProgressionAnalysisResponseBuilder baseResponse(
            WorkoutPlanExercise prescription, ClientWorkoutPlan assignment, ProgressionStrategy strategy,
            int sessions, int sets) {
        return ProgressionAnalysisResponse.builder()
                .workoutPlanExerciseId(prescription.getId())
                .assignmentId(assignment.getId())
                .strategy(strategy)
                .sessionsAnalyzed(sessions)
                .setsAnalyzed(sets)
                .targetLoadKg(prescription.getTargetLoadKg())
                .targetMinReps(prescription.getMinReps() != null ? prescription.getMinReps() : prescription.getReps())
                .targetMaxReps(prescription.getMaxReps() != null ? prescription.getMaxReps() : prescription.getReps());
    }

    private BigDecimal averageIntegers(List<Integer> values) {
        if (values.isEmpty()) return null;
        return BigDecimal.valueOf(values.stream().mapToInt(Integer::intValue).average().orElse(0)).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal averageDecimals(List<BigDecimal> values) {
        if (values.isEmpty()) return null;
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal firstNonNull(BigDecimal first, BigDecimal second) {
        return first != null ? first : second;
    }

    private BigDecimal calculateChangePercent(BigDecimal oldest, BigDecimal latest) {
        if (oldest == null || latest == null || oldest.compareTo(BigDecimal.ZERO) == 0) return null;
        return latest.subtract(oldest)
                .divide(oldest.abs(), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private String resolveTrend(SessionMetrics oldest, SessionMetrics latest) {
        BigDecimal loadChange = calculateChangePercent(oldest.averageLoadKg, latest.averageLoadKg);
        BigDecimal volumeChange = calculateChangePercent(oldest.volumeKg, latest.volumeKg);
        BigDecimal signal = loadChange != null ? loadChange : volumeChange;
        if (signal == null) return "INSUFFICIENT_DATA";
        if (signal.compareTo(new BigDecimal("2.00")) > 0) return "UP";
        if (signal.compareTo(new BigDecimal("-2.00")) < 0) return "DOWN";
        return "STABLE";
    }

    private record SessionMetrics(int sets, BigDecimal averageReps, BigDecimal averageLoadKg,
                                  BigDecimal averageRpe, BigDecimal averageRir, BigDecimal volumeKg) { }

    private record Recommendation(boolean eligible, BigDecimal suggestedLoadKg, Integer suggestedReps,
                                  String action, String reason) {
        static Recommendation eligible(String action, String reason) {
            return new Recommendation(true, null, null, action, reason);
        }
        static Recommendation load(BigDecimal value, String action, String reason) {
            return new Recommendation(true, value.setScale(2, RoundingMode.HALF_UP), null, action, reason);
        }
        static Recommendation reps(int value, String action, String reason) {
            return new Recommendation(true, null, value, action, reason);
        }
        static Recommendation ineligible(String action, String reason) {
            return new Recommendation(false, null, null, action, reason);
        }
    }
}
