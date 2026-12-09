package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.workout.entity.WorkoutLog;
import com.dev.quikkkk.modules.workout.entity.WorkoutLogSet;
import com.dev.quikkkk.modules.workout.entity.WorkoutExecutionSession;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanNode;
import com.dev.quikkkk.modules.workout.enums.WorkoutPlanNodeType;
import com.dev.quikkkk.modules.workout.repository.IWorkoutExecutionSessionRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanExerciseRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanNodeRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogSetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class Student360PerformanceService {
    private static final int MAX_LOGS = 500;

    private final IClientProfileRepository clientRepository;
    private final IWorkoutLogRepository logRepository;
    private final IWorkoutLogSetRepository setRepository;
    private final IWorkoutExecutionSessionRepository executionRepository;
    private final IWorkoutPlanExerciseRepository planExerciseRepository;
    private final IWorkoutPlanNodeRepository planNodeRepository;

    @Transactional(readOnly = true)
    public PerformanceSummary getSummary(String clientId, int days) {
        ClientProfile client = clientRepository.findWithUserById(clientId)
                .orElseThrow(() -> new BusinessException(CLIENT_PROFILE_NOT_FOUND));

        int safeDays = Math.max(7, Math.min(days, 365));
        LocalDateTime to = LocalDateTime.now();
        LocalDateTime from = to.minusDays(safeDays);
        List<WorkoutLog> logs = logRepository.findByClientIdAndDateRange(
                client.getId(), from, to, PageRequest.of(0, MAX_LOGS)).getContent();

        List<WorkoutLogSet> sets = setRepository.findByWorkoutLogIdInOrderByWorkoutLogIdAscSetNumberAsc(
                logs.stream().map(WorkoutLog::getId).toList());

        Map<String, List<WorkoutLogSet>> setsByLog = new HashMap<>();
        for (WorkoutLogSet set : sets) {
            setsByLog.computeIfAbsent(set.getWorkoutLog().getId(), ignored -> new ArrayList<>()).add(set);
        }

        Set<String> sessionKeys = new HashSet<>();
        Map<String, SessionSummary> sessions = new HashMap<>();
        Map<String, ExerciseAggregate> exercises = new HashMap<>();
        BigDecimal totalVolume = BigDecimal.ZERO;
        long totalReps = 0;
        BigDecimal rpeSum = BigDecimal.ZERO;
        long rpeCount = 0;
        long rirCount = 0;
        BigDecimal rirSum = BigDecimal.ZERO;

        for (WorkoutLog log : logs) {
            String sessionKey = log.getExecutionSession() != null ? log.getExecutionSession().getId() : log.getClientWorkoutPlan().getId() + ":" + log.getWorkoutDate().toLocalDate();
            sessionKeys.add(sessionKey);

            BigDecimal sessionVolume = BigDecimal.ZERO;
            int sessionReps = 0;
            BigDecimal sessionRpeSum = BigDecimal.ZERO;
            long sessionRpeCount = 0;

            for (WorkoutLogSet set : setsByLog.getOrDefault(log.getId(), List.of())) {
                BigDecimal volume = volume(set.getWeightUsed(), set.getRepsCompleted());
                if (volume != null) {
                    totalVolume = totalVolume.add(volume);
                    sessionVolume = sessionVolume.add(volume);
                }
                if (set.getRepsCompleted() != null) {
                    totalReps += set.getRepsCompleted();
                    sessionReps += set.getRepsCompleted();
                }
                if (set.getRpe() != null) {
                    rpeSum = rpeSum.add(set.getRpe());
                    rpeCount++;
                    sessionRpeSum = sessionRpeSum.add(set.getRpe());
                    sessionRpeCount++;
                }
                if (set.getRir() != null) {
                    rirSum = rirSum.add(BigDecimal.valueOf(set.getRir()));
                    rirCount++;
                }

                String exerciseId = log.getExercise().getId();
                ExerciseAggregate aggregate = exercises.computeIfAbsent(
                        exerciseId,
                        ignored -> new ExerciseAggregate(exerciseId, log.getExercise().getName()));
                aggregate.add(set);
            }

            String sessionId = sessionKey;
            SessionSummary current = sessions.get(sessionId);
            if (current == null) {
                sessions.put(sessionId, new SessionSummary(
                        sessionId, log.getWorkoutDate(), 1, sessionVolume, sessionReps,
                        sessionRpeCount == 0 ? null : sessionRpeSum.divide(BigDecimal.valueOf(sessionRpeCount), 2, RoundingMode.HALF_UP)));
            } else {
                current.merge(log.getWorkoutDate(), sessionVolume, sessionReps,
                        sessionRpeCount == 0 ? null : sessionRpeSum.divide(BigDecimal.valueOf(sessionRpeCount), 2, RoundingMode.HALF_UP));
            }
        }

        List<ExercisePerformance> topExercises = exercises.values().stream()
                .map(ExerciseAggregate::toResponse)
                .sorted(Comparator.comparing(ExercisePerformance::volumeKg, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(8)
                .toList();

        List<SessionSummary> recentSessions = sessions.values().stream()
                .sorted(Comparator.comparing(SessionSummary::date).reversed())
                .limit(12)
                .toList();

        BigDecimal avgSessionVolume = sessions.isEmpty()
                ? null
                : totalVolume.divide(BigDecimal.valueOf(sessions.size()), 2, RoundingMode.HALF_UP);
        BigDecimal avgRpe = rpeCount == 0 ? null : rpeSum.divide(BigDecimal.valueOf(rpeCount), 2, RoundingMode.HALF_UP);
        BigDecimal avgRir = rirCount == 0 ? null : rirSum.divide(BigDecimal.valueOf(rirCount), 2, RoundingMode.HALF_UP);

        ExecutionTrend executionTrend = buildSessionTrend(clientId, from, to, logs, setsByLog);
        LocalDateTime latestLog = logs.stream().map(WorkoutLog::getWorkoutDate).max(LocalDateTime::compareTo).orElse(null);
        LocalDateTime latestExecution = executionTrend.latest() == null ? null : executionTrend.latest().completedAt();
        LocalDateTime latest = latestLog == null ? latestExecution
                : latestExecution == null ? latestLog
                : latestLog.isAfter(latestExecution) ? latestLog : latestExecution;
        Set<LocalDateTime> activityDates = logs.stream()
                .map(WorkoutLog::getWorkoutDate)
                .map(LocalDateTime::toLocalDate)
                .map(java.time.LocalDate::atStartOfDay)
                .collect(Collectors.toSet());
        executionTrend.sessions().stream()
                .map(SessionTrendPoint::completedAt)
                .filter(Objects::nonNull)
                .map(LocalDateTime::toLocalDate)
                .map(LocalDate::atStartOfDay)
                .forEach(activityDates::add);
        long activeDays = activityDates.size();
        int sessionCount = Math.max(sessions.size(), executionTrend.sessions().size());

        if (logs.isEmpty() && executionTrend.sessions().isEmpty()) {
            return empty(safeDays, from, to);
        }

        return new PerformanceSummary(
                safeDays,
                from,
                to,
                sessionCount,
                activeDays,
                logs.size(),
                sets.size(),
                totalReps,
                scale(totalVolume),
                scale(avgSessionVolume),
                scale(avgRpe),
                scale(avgRir),
                latest,
                topExercises,
                recentSessions,
                trend(logs, setsByLog),
                executionTrend
        );
    }

    private PerformanceSummary empty(int days, LocalDateTime from, LocalDateTime to) {
        return new PerformanceSummary(days, from, to, 0, 0, 0, 0, 0,
                BigDecimal.ZERO, null, null, null, null, List.of(), List.of(), "INSUFFICIENT_DATA",
                new ExecutionTrend(List.of(), null));
    }

    private String trend(List<WorkoutLog> logs, Map<String, List<WorkoutLogSet>> setsByLog) {
        if (logs.size() < 4) return "INSUFFICIENT_DATA";
        List<WorkoutLog> chronological = new ArrayList<>(logs);
        chronological.sort(Comparator.comparing(WorkoutLog::getWorkoutDate));
        int split = chronological.size() / 2;
        BigDecimal first = averageVolume(chronological.subList(0, split), setsByLog);
        BigDecimal second = averageVolume(chronological.subList(split, chronological.size()), setsByLog);
        if (first == null || first.compareTo(BigDecimal.ZERO) == 0 || second == null) return "INSUFFICIENT_DATA";
        BigDecimal change = second.subtract(first).multiply(BigDecimal.valueOf(100))
                .divide(first, 2, RoundingMode.HALF_UP);
        if (change.compareTo(BigDecimal.valueOf(5)) > 0) return "UP";
        if (change.compareTo(BigDecimal.valueOf(-5)) < 0) return "DOWN";
        return "STABLE";
    }

    private BigDecimal averageVolume(List<WorkoutLog> logs, Map<String, List<WorkoutLogSet>> setsByLog) {
        if (logs.isEmpty()) return null;
        BigDecimal total = BigDecimal.ZERO;
        for (WorkoutLog log : logs) {
            for (WorkoutLogSet set : setsByLog.getOrDefault(log.getId(), List.of())) {
                BigDecimal value = volume(set.getWeightUsed(), set.getRepsCompleted());
                if (value != null) total = total.add(value);
            }
        }
        return total.divide(BigDecimal.valueOf(logs.size()), 2, RoundingMode.HALF_UP);
    }

    private ExecutionTrend buildSessionTrend(
            String clientId,
            LocalDateTime from,
            LocalDateTime to,
            List<WorkoutLog> logs,
            Map<String, List<WorkoutLogSet>> setsByLog) {

        var executions = executionRepository.findCompletedByClientIdAndDateRange(
                clientId, from, to, PageRequest.of(0, 24)).getContent();

        Map<String, List<WorkoutLog>> logsByExecution = logs.stream()
                .filter(log -> log.getExecutionSession() != null)
                .collect(Collectors.groupingBy(log -> log.getExecutionSession().getId()));

        List<SessionTrendPoint> points = new ArrayList<>();

        for (WorkoutExecutionSession execution : executions) {
            List<WorkoutLog> executionLogs = logsByExecution.getOrDefault(execution.getId(), List.of());
            Set<String> prescriptionIds = new HashSet<>();
            int sets = 0;
            long reps = 0;
            BigDecimal total = BigDecimal.ZERO;
            BigDecimal rpeSum = BigDecimal.ZERO;
            int rpeCount = 0;

            for (WorkoutLog log : executionLogs) {
                if (log.getWorkoutPlanExercise() != null) {
                    prescriptionIds.add(log.getWorkoutPlanExercise().getId());
                }
                for (WorkoutLogSet set : setsByLog.getOrDefault(log.getId(), List.of())) {
                    sets++;
                    if (set.getRepsCompleted() != null) reps += set.getRepsCompleted();
                    BigDecimal value = volume(set.getWeightUsed(), set.getRepsCompleted());
                    if (value != null) total = total.add(value);
                    if (set.getRpe() != null) {
                        rpeSum = rpeSum.add(set.getRpe());
                        rpeCount++;
                    }
                }
            }

            int prescribed = countPrescribedExercises(execution);
            int completed = prescriptionIds.size();
            BigDecimal adherence = prescribed == 0
                    ? BigDecimal.ZERO.setScale(1)
                    : BigDecimal.valueOf(completed).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(prescribed), 1, RoundingMode.HALF_UP);
            BigDecimal averageRpe = rpeCount == 0 ? null
                    : rpeSum.divide(BigDecimal.valueOf(rpeCount), 1, RoundingMode.HALF_UP);
            points.add(new SessionTrendPoint(
                    execution.getId(),
                    execution.getClientWorkoutPlan().getId(),
                    execution.getWeekNumber(),
                    execution.getSessionNumber(),
                    execution.getCompletedAt(),
                    completed,
                    sets,
                    reps,
                    scale(total),
                    scale(averageRpe),
                    execution.getFeedbackRating(),
                    null,
                    adherence
            ));
        }

        List<SessionTrendPoint> withChanges = new ArrayList<>(points.size());
        for (int i = 0; i < points.size(); i++) {
            SessionTrendPoint current = points.get(i);
            SessionTrendPoint older = i + 1 < points.size() ? points.get(i + 1) : null;
            BigDecimal change = older == null || older.volumeKg() == null || older.volumeKg().compareTo(BigDecimal.ZERO) <= 0
                    ? null
                    : current.volumeKg().subtract(older.volumeKg())
                        .multiply(BigDecimal.valueOf(100))
                        .divide(older.volumeKg(), 1, RoundingMode.HALF_UP);
            withChanges.add(new SessionTrendPoint(
                    current.executionId(), current.assignmentId(), current.weekNumber(), current.sessionNumber(),
                    current.completedAt(), current.exercises(), current.sets(), current.reps(), current.volumeKg(),
                    current.averageRpe(), current.feedbackRating(), change, current.sessionAdherencePercent()));
        }

        return new ExecutionTrend(withChanges, withChanges.isEmpty() ? null : withChanges.get(0));
    }

    private int countPrescribedExercises(WorkoutExecutionSession execution) {
        String planId = execution.getClientWorkoutPlan().getWorkoutPlan().getId();
        int week = execution.getWeekNumber();
        int sessionNumber = execution.getSessionNumber();

        List<WorkoutPlanExercise> exercises = planExerciseRepository
                .findByWorkoutPlanIdOrderByDayNumberAscOrderIndexAsc(planId);
        Optional<WorkoutPlanNode> session = planNodeRepository
                .findFirstByWorkoutPlanIdAndNodeTypeAndWeekNumberAndSessionNumber(
                        planId, WorkoutPlanNodeType.SESSION, week, sessionNumber);

        if (session.isPresent()) {
            String nodeId = session.get().getId();
            return (int) exercises.stream()
                    .filter(exercise -> exercise.getStructureNode() != null
                            && nodeId.equals(exercise.getStructureNode().getId()))
                    .count();
        }

        if (planNodeRepository.existsByWorkoutPlanIdAndNodeTypeAndWeekNumber(
                planId, WorkoutPlanNodeType.SESSION, week)) {
            return 0;
        }

        return (int) exercises.stream()
                .filter(exercise -> exercise.getStructureNode() == null
                        && sessionNumber == exercise.getDayNumber())
                .count();
    }

    private static BigDecimal volume(BigDecimal weight, Integer reps) {
        return weight == null || reps == null ? null : weight.multiply(BigDecimal.valueOf(reps));
    }

    private static BigDecimal scale(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    private static final class ExerciseAggregate {
        private final String id;
        private final String name;
        private BigDecimal volume = BigDecimal.ZERO;
        private int sets;
        private int reps;
        private BigDecimal bestLoad;
        private BigDecimal bestOneRm;

        private ExerciseAggregate(String id, String name) {
            this.id = id;
            this.name = name;
        }

        private void add(WorkoutLogSet set) {
            sets++;
            if (set.getRepsCompleted() != null) reps += set.getRepsCompleted();
            if (set.getWeightUsed() != null && set.getRepsCompleted() != null) {
                volume = volume.add(set.getWeightUsed().multiply(BigDecimal.valueOf(set.getRepsCompleted())));
                bestLoad = bestLoad == null || set.getWeightUsed().compareTo(bestLoad) > 0 ? set.getWeightUsed() : bestLoad;
                BigDecimal oneRm = set.getWeightUsed().multiply(BigDecimal.ONE.add(
                        BigDecimal.valueOf(set.getRepsCompleted()).divide(BigDecimal.TEN, 4, RoundingMode.HALF_UP)));
                bestOneRm = bestOneRm == null || oneRm.compareTo(bestOneRm) > 0 ? oneRm : bestOneRm;
            }
        }

        private ExercisePerformance toResponse() {
            return new ExercisePerformance(id, name, sets, reps, scale(volume), scale(bestLoad), scale(bestOneRm));
        }
    }

    public record PerformanceSummary(
            int periodDays, LocalDateTime from, LocalDateTime to,
            int sessions, long activeDays, int logs, int sets, long reps,
            BigDecimal totalVolumeKg, BigDecimal averageSessionVolumeKg,
            BigDecimal averageRpe, BigDecimal averageRir,
            LocalDateTime latestSession, List<ExercisePerformance> topExercises,
            List<SessionSummary> recentSessions, String trend,
            ExecutionTrend executionTrend) { public PerformanceSummary(int periodDays, LocalDateTime from, LocalDateTime to, int sessions, long activeDays, int logs, int sets, long reps, BigDecimal totalVolumeKg, BigDecimal averageSessionVolumeKg, BigDecimal averageRpe, BigDecimal averageRir, LocalDateTime latestSession, List<ExercisePerformance> topExercises, List<SessionSummary> recentSessions, String trend) { this(periodDays, from, to, sessions, activeDays, logs, sets, reps, totalVolumeKg, averageSessionVolumeKg, averageRpe, averageRir, latestSession, topExercises, recentSessions, trend, null); } }

    public record ExecutionTrend(
            List<SessionTrendPoint> sessions,
            SessionTrendPoint latest) {}

    public record SessionTrendPoint(
            String executionId,
            String assignmentId,
            int weekNumber,
            int sessionNumber,
            LocalDateTime completedAt,
            int exercises,
            int sets,
            long reps,
            BigDecimal volumeKg,
            BigDecimal averageRpe,
            Integer feedbackRating,
            BigDecimal volumeChangePercent,
            BigDecimal sessionAdherencePercent) {}

    public record ExercisePerformance(
            String exerciseId, String exerciseName, int sets, int reps,
            BigDecimal volumeKg, BigDecimal bestLoadKg, BigDecimal estimatedOneRepMaxKg) {}

    public static class SessionSummary {
        private final String id;
        private LocalDateTime date;
        private int exercises;
        private BigDecimal volumeKg;
        private int reps;
        private BigDecimal averageRpe;

        public SessionSummary(String id, LocalDateTime date, int exercises, BigDecimal volumeKg, int reps, BigDecimal averageRpe) {
            this.id = id; this.date = date; this.exercises = exercises; this.volumeKg = volumeKg; this.reps = reps; this.averageRpe = averageRpe;
        }
        public void merge(LocalDateTime date, BigDecimal volume, int reps, BigDecimal rpe) {
            if (date.isAfter(this.date)) this.date = date;
            this.exercises++;
            this.volumeKg = this.volumeKg.add(volume);
            this.reps += reps;
            if (rpe != null) this.averageRpe = this.averageRpe == null ? rpe : this.averageRpe.add(rpe).divide(BigDecimal.TWO, 2, RoundingMode.HALF_UP);
        }
        public String id(){return id;} public LocalDateTime date(){return date;} public int exercises(){return exercises;}
        public BigDecimal volumeKg(){return scale(volumeKg);} public int reps(){return reps;} public BigDecimal averageRpe(){return scale(averageRpe);}
    }
}
