package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import com.dev.quikkkk.modules.workout.dto.request.*;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutExecutionSessionResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutExecutionSummaryResponse;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutExecutionSession;
import com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus;
import com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutExecutionSessionRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogSetRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutFeedbackRepository;
import com.dev.quikkkk.modules.workout.service.IClientWorkoutPlanService;
import com.dev.quikkkk.modules.workout.service.IWorkoutExecutionSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_ASSIGNMENT_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.INVALID_ASSIGNMENT_STATUS;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_LOG_ACCESS_DENIED;

@Service
@RequiredArgsConstructor
public class WorkoutExecutionSessionServiceImpl implements IWorkoutExecutionSessionService {
    private final IWorkoutExecutionSessionRepository repository;
    private final IClientWorkoutPlanRepository assignmentRepository;
    private final ClientProfileUtils clientProfileUtils;
    private final IWorkoutLogRepository workoutLogRepository;
    private final IWorkoutLogSetRepository workoutLogSetRepository;
    private final IWorkoutFeedbackRepository workoutFeedbackRepository;
    private final IClientWorkoutPlanService clientWorkoutPlanService;

    @Override
    @Transactional
    public WorkoutExecutionSessionResponse start(StartWorkoutExecutionRequest request) {
        var client = clientProfileUtils.getCurrentClientProfile();
        ClientWorkoutPlan assignment = assignmentRepository.findAssignmentByClientIdAndAssignmentId(client.getId(), request.getAssignmentId())
                .orElseThrow(() -> new BusinessException(CLIENT_ASSIGNMENT_NOT_FOUND));
        if (assignment.getStatus() == ClientWorkoutStatus.COMPLETED || assignment.getStatus() == ClientWorkoutStatus.CANCELLED) {
            throw new BusinessException(INVALID_ASSIGNMENT_STATUS);
        }
        if (assignment.getStartDate() != null && assignment.getStartDate().isAfter(LocalDateTime.now())) {
            throw new BusinessException(INVALID_ASSIGNMENT_STATUS);
        }

        Integer durationWeeks = assignment.getWorkoutPlan().getDurationWeeks();
        Integer sessionsPerWeek = assignment.getWorkoutPlan().getSessionsPerWeek();
        if (durationWeeks != null && (request.getWeekNumber() < 1 || request.getWeekNumber() > durationWeeks)) {
            throw new BusinessException(INVALID_ASSIGNMENT_STATUS);
        }
        if (sessionsPerWeek != null && (request.getSessionNumber() < 1 || request.getSessionNumber() > sessionsPerWeek)) {
            throw new BusinessException(INVALID_ASSIGNMENT_STATUS);
        }

        List<WorkoutExecutionStatus> openStatuses = List.of(WorkoutExecutionStatus.ACTIVE, WorkoutExecutionStatus.PAUSED);
        var existing = repository.findOpenSessions(request.getAssignmentId(), request.getWeekNumber(), request.getSessionNumber(), openStatuses);
        if (!existing.isEmpty()) return toResponse(existing.get(0));

        if (assignment.getStatus() == ClientWorkoutStatus.ASSIGNED) {
            assignment.start();
            assignmentRepository.save(assignment);
        }

        WorkoutExecutionSession session = new WorkoutExecutionSession();
        session.setClientWorkoutPlan(assignment);
        session.setWeekNumber(request.getWeekNumber());
        session.setSessionNumber(request.getSessionNumber());
        session.setStatus(WorkoutExecutionStatus.ACTIVE);
        session.setStartedAt(LocalDateTime.now());
        session.setLastHeartbeatAt(LocalDateTime.now());
        session.setElapsedSeconds(0);
        session.setCreatedBy(SecurityUtils.getCurrentUserId());
        return toResponse(repository.save(session));
    }

    @Override @Transactional(readOnly = true)
    public WorkoutExecutionSessionResponse get(String id) {
        var client = clientProfileUtils.getCurrentClientProfile();
        WorkoutExecutionSession session = repository.findById(id).orElseThrow(() -> new BusinessException(WORKOUT_LOG_ACCESS_DENIED));
        ensureClient(session, client.getId());
        return toResponse(session);
    }

    @Override @Transactional(readOnly = true)
    public List<WorkoutExecutionSessionResponse> getMyActive() {
        var client = clientProfileUtils.getCurrentClientProfile();
        return repository.findActiveByClientId(client.getId()).stream().map(this::toResponse).toList();
    }

    @Override @Transactional
    public WorkoutExecutionSessionResponse pause(String id) {
        return mutate(id, session -> {
            requireStatus(session, WorkoutExecutionStatus.ACTIVE);
            session.setStatus(WorkoutExecutionStatus.PAUSED);
            session.setPausedAt(LocalDateTime.now());
        });
    }

    @Override @Transactional
    public WorkoutExecutionSessionResponse resume(String id) {
        return mutate(id, session -> {
            requireStatus(session, WorkoutExecutionStatus.PAUSED);
            session.setStatus(WorkoutExecutionStatus.ACTIVE);
            session.setPausedAt(null);
            session.setLastHeartbeatAt(LocalDateTime.now());
        });
    }

    @Override @Transactional
    public WorkoutExecutionSessionResponse heartbeat(String id, WorkoutExecutionHeartbeatRequest request) {
        return mutate(id, session -> {
            if (session.getStatus() != WorkoutExecutionStatus.ACTIVE && session.getStatus() != WorkoutExecutionStatus.PAUSED) {
                throw new BusinessException(INVALID_ASSIGNMENT_STATUS);
            }
            if (request.getElapsedSeconds() != null && request.getElapsedSeconds() >= session.getElapsedSeconds()) {
                session.setElapsedSeconds(request.getElapsedSeconds());
            }
            session.setLastHeartbeatAt(LocalDateTime.now());
        });
    }

    @Override @Transactional
    public WorkoutExecutionSessionResponse complete(String id, CompleteWorkoutExecutionRequest request) {
        WorkoutExecutionSessionResponse response = mutate(id, session -> {
            if (session.getStatus() != WorkoutExecutionStatus.ACTIVE && session.getStatus() != WorkoutExecutionStatus.PAUSED) {
                throw new BusinessException(INVALID_ASSIGNMENT_STATUS);
            }
            if (request.getElapsedSeconds() != null && request.getElapsedSeconds() >= session.getElapsedSeconds()) {
                session.setElapsedSeconds(request.getElapsedSeconds());
            }
            session.setFeedbackRating(request.getFeedbackRating());
            session.setFeedbackNote(request.getFeedbackNote());
            session.setStatus(WorkoutExecutionStatus.COMPLETED);
            session.setCompletedAt(LocalDateTime.now());
            session.setLastHeartbeatAt(LocalDateTime.now());
        });
        refreshAssignmentCompletion(response.getAssignmentId());
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public WorkoutExecutionSummaryResponse summary(String id) {
        var client = clientProfileUtils.getCurrentClientProfile();
        WorkoutExecutionSession session = repository.findById(id)
                .orElseThrow(() -> new BusinessException(WORKOUT_LOG_ACCESS_DENIED));
        ensureClient(session, client.getId());

        var prescription = clientWorkoutPlanService.getAssignmentPrescription(
                session.getClientWorkoutPlan().getId(),
                session.getWeekNumber(),
                session.getSessionNumber()
        );
        List<com.dev.quikkkk.modules.workout.entity.WorkoutLog> logs =
                workoutLogRepository.findByExecutionSessionIdOrderByWorkoutDateAsc(id);
        Set<String> completedPrescriptionIds = new HashSet<>();
        int completedSets = 0;
        int totalReps = 0;
        BigDecimal totalVolume = BigDecimal.ZERO;
        BigDecimal rpeSum = BigDecimal.ZERO;
        int rpeCount = 0;

        for (var log : logs) {
            if (log.getWorkoutPlanExercise() != null) {
                completedPrescriptionIds.add(log.getWorkoutPlanExercise().getId());
            }
            var sets = workoutLogSetRepository.findByWorkoutLogIdOrderBySetNumberAsc(log.getId());
            completedSets += sets.size();
            for (var set : sets) {
                if (set.getRepsCompleted() != null) totalReps += set.getRepsCompleted();
                if (set.getWeightUsed() != null && set.getRepsCompleted() != null) {
                    totalVolume = totalVolume.add(set.getWeightUsed().multiply(BigDecimal.valueOf(set.getRepsCompleted())));
                }
                if (set.getRpe() != null) {
                    rpeSum = rpeSum.add(set.getRpe());
                    rpeCount++;
                }
            }
        }

        int prescribed = prescription.size();
        int completed = completedPrescriptionIds.size();
        BigDecimal adherence = prescribed == 0
                ? BigDecimal.ZERO.setScale(1)
                : BigDecimal.valueOf(completed)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(prescribed), 1, RoundingMode.HALF_UP);
        BigDecimal averageRpe = rpeCount == 0
                ? null
                : rpeSum.divide(BigDecimal.valueOf(rpeCount), 1, RoundingMode.HALF_UP);

        BigDecimal previousVolume = null;
        BigDecimal volumeChangePercent = null;
        if (session.getCompletedAt() != null) {
            var previous = repository.findFirstByClientWorkoutPlanIdAndStatusAndCompletedAtBeforeOrderByCompletedAtDesc(
                    session.getClientWorkoutPlan().getId(),
                    WorkoutExecutionStatus.COMPLETED,
                    session.getCompletedAt()
            );
            if (previous.isPresent()) {
                previousVolume = executionVolume(previous.get().getId());
                if (previousVolume != null && previousVolume.compareTo(BigDecimal.ZERO) > 0) {
                    volumeChangePercent = totalVolume
                            .subtract(previousVolume)
                            .multiply(BigDecimal.valueOf(100))
                            .divide(previousVolume, 1, RoundingMode.HALF_UP);
                }
            }
        }

        var linkedFeedback = workoutFeedbackRepository.findFirstByExecutionSessionId(session.getId()).orElse(null);
        Integer summaryFeedbackRating = linkedFeedback == null ? session.getFeedbackRating() : linkedFeedback.getRating();
        String summaryFeedbackNote = linkedFeedback == null ? session.getFeedbackNote() : linkedFeedback.getComment();

        return WorkoutExecutionSummaryResponse.builder()
                .executionId(session.getId())
                .assignmentId(session.getClientWorkoutPlan().getId())
                .planName(session.getClientWorkoutPlan().getWorkoutPlan().getName())
                .weekNumber(session.getWeekNumber())
                .sessionNumber(session.getSessionNumber())
                .status(session.getStatus())
                .prescribedExercises(prescribed)
                .completedExercises(completed)
                .completedSets(completedSets)
                .totalReps(totalReps)
                .totalVolumeKg(totalVolume.setScale(2, RoundingMode.HALF_UP))
                .previousTotalVolumeKg(previousVolume == null ? null : previousVolume.setScale(2, RoundingMode.HALF_UP))
                .volumeChangePercent(volumeChangePercent)
                .averageRpe(averageRpe)
                .sessionAdherencePercent(adherence)
                .feedbackRating(summaryFeedbackRating)
                .feedbackNote(summaryFeedbackNote)
                .completedAt(session.getCompletedAt())
                .build();
    }

    @Override
    @Transactional
    public int recoverStaleExecutions(LocalDateTime activeCutoff, LocalDateTime pausedCutoff) {
        int recovered = 0;
        for (WorkoutExecutionSession session : repository.findStaleActiveSessions(activeCutoff)) {
            markAbandoned(session);
            recovered++;
        }
        for (WorkoutExecutionSession session : repository.findStalePausedSessions(pausedCutoff)) {
            markAbandoned(session);
            recovered++;
        }
        return recovered;
    }

    private void refreshAssignmentCompletion(String assignmentId) {
        ClientWorkoutPlan assignment = assignmentRepository.findByIdForUpdate(assignmentId)
                .orElseThrow(() -> new BusinessException(CLIENT_ASSIGNMENT_NOT_FOUND));
        if (assignment.getStatus() == ClientWorkoutStatus.CANCELLED) return;

        Integer durationWeeks = assignment.getWorkoutPlan().getDurationWeeks();
        Integer sessionsPerWeek = assignment.getWorkoutPlan().getSessionsPerWeek();
        int expected = durationWeeks != null && durationWeeks > 0 && sessionsPerWeek != null && sessionsPerWeek > 0
                ? durationWeeks * sessionsPerWeek
                : 0;

        if (expected == 0) {
            return;
        }

        long completed = repository.findByClientWorkoutPlanIdAndStatusOrderByCompletedAtAsc(
                        assignmentId, WorkoutExecutionStatus.COMPLETED)
                .stream()
                .map(session -> session.getWeekNumber() + ":" + session.getSessionNumber())
                .distinct()
                .count();
        double percentage = Math.min(100.0, completed * 100.0 / expected);
        if (assignment.getCompletionPercentage() == null
                || Double.compare(assignment.getCompletionPercentage(), percentage) != 0) {
            assignment.setCompletionPercentage(percentage);
            assignmentRepository.save(assignment);
        }
    }

    private BigDecimal executionVolume(String executionSessionId) {
        return workoutLogSetRepository.findByWorkoutLogIdInOrderByWorkoutLogIdAscSetNumberAsc(workoutLogRepository.findByExecutionSessionIdOrderByWorkoutDateAsc(executionSessionId).stream().map(com.dev.quikkkk.modules.workout.entity.WorkoutLog::getId).toList()).stream().filter(s -> s.getWeightUsed() != null && s.getRepsCompleted() != null).map(s -> s.getWeightUsed().multiply(BigDecimal.valueOf(s.getRepsCompleted()))).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void markAbandoned(WorkoutExecutionSession session) {
        if (session.getStatus() != WorkoutExecutionStatus.ACTIVE
                && session.getStatus() != WorkoutExecutionStatus.PAUSED) return;
        session.setStatus(WorkoutExecutionStatus.ABANDONED);
        session.setCompletedAt(LocalDateTime.now());
        session.setLastHeartbeatAt(LocalDateTime.now());
    }

    @Override @Transactional
    public WorkoutExecutionSessionResponse abandon(String id) {
        return mutate(id, session -> {
            if (session.getStatus() != WorkoutExecutionStatus.ACTIVE && session.getStatus() != WorkoutExecutionStatus.PAUSED) {
                throw new BusinessException(INVALID_ASSIGNMENT_STATUS);
            }
            session.setStatus(WorkoutExecutionStatus.ABANDONED);
            session.setCompletedAt(LocalDateTime.now());
            session.setLastHeartbeatAt(LocalDateTime.now());
        });
    }

    private WorkoutExecutionSessionResponse mutate(String id, java.util.function.Consumer<WorkoutExecutionSession> mutation) {
        var client = clientProfileUtils.getCurrentClientProfile();
        WorkoutExecutionSession session = repository.findByIdForUpdate(id).orElseThrow(() -> new BusinessException(WORKOUT_LOG_ACCESS_DENIED));
        ensureClient(session, client.getId());
        mutation.accept(session);
        return toResponse(session);
    }

    private void ensureClient(WorkoutExecutionSession session, String clientId) {
        if (!session.getClientWorkoutPlan().getClient().getId().equals(clientId)) {
            throw new BusinessException(WORKOUT_LOG_ACCESS_DENIED);
        }
    }

    private void requireStatus(WorkoutExecutionSession session, WorkoutExecutionStatus expected) {
        if (session.getStatus() != expected) throw new BusinessException(INVALID_ASSIGNMENT_STATUS);
    }

    private WorkoutExecutionSessionResponse toResponse(WorkoutExecutionSession s) {
        return WorkoutExecutionSessionResponse.builder()
                .id(s.getId())
                .assignmentId(s.getClientWorkoutPlan().getId())
                .planName(s.getClientWorkoutPlan().getWorkoutPlan().getName())
                .weekNumber(s.getWeekNumber())
                .sessionNumber(s.getSessionNumber())
                .status(s.getStatus())
                .startedAt(s.getStartedAt())
                .pausedAt(s.getPausedAt())
                .completedAt(s.getCompletedAt())
                .elapsedSeconds(s.getElapsedSeconds())
                .lastHeartbeatAt(s.getLastHeartbeatAt())
                .feedbackRating(s.getFeedbackRating())
                .feedbackNote(s.getFeedbackNote())
                .build();
    }
}
