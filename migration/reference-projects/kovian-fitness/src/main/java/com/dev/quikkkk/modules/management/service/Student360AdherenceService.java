package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutLog;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogRepository;
import com.dev.quikkkk.modules.workout.entity.WorkoutExecutionSession;
import com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus;
import com.dev.quikkkk.modules.workout.repository.IWorkoutExecutionSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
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
public class Student360AdherenceService {
    private static final int MAX_ASSIGNMENTS = 20;
    private static final int MAX_LOGS = 1000;
    private static final int MAX_EXECUTIONS = 500;

    private final IClientProfileRepository clientRepository;
    private final IClientWorkoutPlanRepository assignmentRepository;
    private final IWorkoutLogRepository logRepository;
    private final IWorkoutExecutionSessionRepository executionRepository;

    @Transactional(readOnly = true)
    public AdherenceSummary getSummary(String clientId, int days) {
        ClientProfile client = clientRepository.findWithUserById(clientId)
                .orElseThrow(() -> new BusinessException(CLIENT_PROFILE_NOT_FOUND));

        int safeDays = Math.max(7, Math.min(days, 365));
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(safeDays - 1L);
        LocalDateTime fromDateTime = from.atStartOfDay();
        LocalDateTime toDateTime = today.plusDays(1).atStartOfDay();

        List<ClientWorkoutPlan> assignments = assignmentRepository.findByClientId(clientId).stream()
                .sorted(Comparator.comparing(ClientWorkoutPlan::getAssignedDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(MAX_ASSIGNMENTS)
                .toList();

        List<WorkoutLog> logs = logRepository.findByClientIdAndDateRange(
                clientId, fromDateTime, toDateTime, PageRequest.of(0, MAX_LOGS)).getContent();
        List<WorkoutExecutionSession> executions = executionRepository.findCompletedByClientIdAndDateRange(
                clientId, fromDateTime, toDateTime, PageRequest.of(0, MAX_EXECUTIONS)).getContent();

        Map<String, List<WorkoutExecutionSession>> executionsByAssignment = new HashMap<>();
        Map<String, Set<LocalDate>> realizedLegacyDatesByAssignment = new HashMap<>();
        Map<LocalDate, Set<String>> realizedByDay = new HashMap<>();
        Set<String> assignmentsWithExecutionHistory = new HashSet<>();

        for (WorkoutExecutionSession execution : executions) {
            if (execution.getClientWorkoutPlan() == null || execution.getCompletedAt() == null
                    || execution.getStatus() != WorkoutExecutionStatus.COMPLETED) continue;
            String assignmentId = execution.getClientWorkoutPlan().getId();
            LocalDate date = execution.getCompletedAt().toLocalDate();
            assignmentsWithExecutionHistory.add(assignmentId);
            executionsByAssignment.computeIfAbsent(assignmentId, ignored -> new ArrayList<>())
                    .add(execution);
            realizedByDay.computeIfAbsent(date, ignored -> new HashSet<>()).add(assignmentId);
        }

        // Legacy/manual logs remain the compatibility source only for assignments
        // that do not yet have execution-session history.
        for (WorkoutLog log : logs) {
            if (log.getClientWorkoutPlan() == null || log.getWorkoutDate() == null) continue;
            String assignmentId = log.getClientWorkoutPlan().getId();
            if (assignmentsWithExecutionHistory.contains(assignmentId)) continue;
            LocalDate date = log.getWorkoutDate().toLocalDate();
            realizedLegacyDatesByAssignment.computeIfAbsent(assignmentId, ignored -> new HashSet<>()).add(date);
            realizedByDay.computeIfAbsent(date, ignored -> new HashSet<>()).add(assignmentId);
        }

        int expected = 0;
        int realized = 0;
        List<AssignmentAdherence> assignmentDetails = new ArrayList<>();

        for (ClientWorkoutPlan assignment : assignments) {
            LocalDate assignmentStart = dateOf(assignment.getStartDate(), assignment.getAssignedDate(), from);
            LocalDate assignmentEnd = dateOf(assignment.getEndDate(), today.plusDays(1).atStartOfDay(), today);

            LocalDate activeFrom = assignmentStart.isAfter(from) ? assignmentStart : from;
            LocalDate activeTo = assignmentEnd.isBefore(today) ? assignmentEnd : today;
            if (activeTo.isBefore(activeFrom)) continue;

            int sessionsPerWeek = Optional.ofNullable(assignment.getWorkoutPlan())
                    .map(plan -> plan.getSessionsPerWeek())
                    .orElse(0);
            if (sessionsPerWeek <= 0) continue;

            long activeDays = ChronoUnit.DAYS.between(activeFrom, activeTo) + 1;
            int assignmentExpected = (int) Math.ceil(activeDays / 7.0 * sessionsPerWeek);
            int assignmentRealized;
            if (assignmentsWithExecutionHistory.contains(assignment.getId())) {
                assignmentRealized = (int) executionsByAssignment
                        .getOrDefault(assignment.getId(), List.of())
                        .stream()
                        .filter(execution -> {
                            LocalDate date = execution.getCompletedAt().toLocalDate();
                            return !date.isBefore(activeFrom) && !date.isAfter(activeTo);
                        })
                        .map(execution -> execution.getWeekNumber() + ":" + execution.getSessionNumber())
                        .distinct()
                        .count();
            } else {
                assignmentRealized = (int) realizedLegacyDatesByAssignment
                        .getOrDefault(assignment.getId(), Set.of())
                        .stream()
                        .filter(date -> !date.isBefore(activeFrom) && !date.isAfter(activeTo))
                        .count();
            }
            expected += assignmentExpected;
            realized += Math.min(assignmentRealized, assignmentExpected);

            BigDecimal adherence = assignmentExpected == 0 ? BigDecimal.ZERO :
                    BigDecimal.valueOf(assignmentRealized)
                            .multiply(BigDecimal.valueOf(100))
                            .divide(BigDecimal.valueOf(assignmentExpected), 1, RoundingMode.HALF_UP);

            assignmentDetails.add(new AssignmentAdherence(
                    assignment.getId(),
                    assignment.getWorkoutPlan().getName(),
                    assignmentExpected,
                    assignmentRealized,
                    adherence,
                    assignment.getStatus().name()
            ));
        }

        BigDecimal adherence = expected == 0 ? null :
                BigDecimal.valueOf(realized).multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(expected), 1, RoundingMode.HALF_UP);

        LocalDate latestExecution = executions.stream()
                .filter(e -> e.getCompletedAt() != null)
                .map(e -> e.getCompletedAt().toLocalDate())
                .max(LocalDate::compareTo)
                .orElse(null);
        LocalDate latestLegacyLog = logs.stream()
                .filter(log -> log.getClientWorkoutPlan() != null
                        && !assignmentsWithExecutionHistory.contains(log.getClientWorkoutPlan().getId()))
                .map(l -> l.getWorkoutDate().toLocalDate())
                .max(LocalDate::compareTo)
                .orElse(null);
        LocalDate latest = latestExecution != null ? latestExecution : latestLegacyLog;
        long inactiveDays = latest == null ? safeDays : ChronoUnit.DAYS.between(latest, today);

        List<AttentionItem> attention = new ArrayList<>();
        if (expected > 0 && adherence != null && adherence.compareTo(BigDecimal.valueOf(70)) < 0) {
            attention.add(new AttentionItem("LOW_ADHERENCE", "Aderência abaixo de 70%",
                    "A frequência realizada está abaixo do esperado para o período.", "MEDIUM"));
        }
        if (latest == null) {
            attention.add(new AttentionItem("NO_EXECUTION", "Sem execução registrada",
                    "Não há treino executado no período analisado.", "HIGH"));
        } else if (inactiveDays >= 14) {
            attention.add(new AttentionItem("LONG_INACTIVITY", "Inatividade prolongada",
                    "Não há execução registrada há pelo menos 14 dias.", "HIGH"));
        } else if (inactiveDays >= 7) {
            attention.add(new AttentionItem("ACTIVITY_DROP", "Queda de atividade",
                    "Não há execução registrada há pelo menos 7 dias.", "MEDIUM"));
        }
        if (expected > 0 && realized == 0) {
            attention.add(new AttentionItem("ZERO_ADHERENCE", "Nenhuma sessão realizada",
                    "Existe prescrição ativa, mas nenhuma sessão foi registrada no período.", "HIGH"));
        }

        int currentStreak = calculateCurrentStreak(realizedByDay, today);
        return new AdherenceSummary(
                safeDays, from, today, expected, realized, adherence, latest,
                inactiveDays, currentStreak, attention,
                assignmentDetails.stream().sorted(Comparator.comparing(AssignmentAdherence::adherence, Comparator.nullsLast(Comparator.reverseOrder()))).toList()
        );
    }

    private int calculateCurrentStreak(Map<LocalDate, Set<String>> realizedByDay, LocalDate today) {
        int streak = 0;
        LocalDate cursor = today;
        while (realizedByDay.containsKey(cursor) && !realizedByDay.get(cursor).isEmpty()) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private LocalDate dateOf(LocalDateTime primary, LocalDateTime fallback, LocalDate defaultValue) {
        if (primary != null) return primary.toLocalDate();
        if (fallback != null) return fallback.toLocalDate();
        return defaultValue;
    }

    public record AdherenceSummary(
            int periodDays, LocalDate from, LocalDate to,
            int expectedSessions, int realizedSessions, BigDecimal adherencePercentage,
            LocalDate latestSession, long inactiveDays, int currentStreak,
            List<AttentionItem> attention, List<AssignmentAdherence> assignments) {}

    public record AttentionItem(String code, String title, String description, String severity) {}

    public record AssignmentAdherence(
            String assignmentId, String planName, int expectedSessions, int realizedSessions,
            BigDecimal adherence, String status) {}
}
