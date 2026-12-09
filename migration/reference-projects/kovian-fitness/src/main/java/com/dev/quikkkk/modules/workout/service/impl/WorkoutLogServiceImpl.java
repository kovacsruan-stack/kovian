package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.modules.workout.dto.request.LogWorkoutRequest;
import com.dev.quikkkk.modules.workout.dto.request.CreateWorkoutLogSetRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdateLogWorkoutRequest;
import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutLogResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutLogSetResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPerformanceHistoryResponse;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.workout.entity.WorkoutLog;
import com.dev.quikkkk.modules.workout.entity.WorkoutLogSet;
import com.dev.quikkkk.modules.workout.entity.MovementEvidence;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutExecutionSession;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.workout.mapper.WorkoutLogMapper;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IExerciseRelationshipRepository;
import com.dev.quikkkk.modules.workout.repository.IExerciseRepository;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogRepository;
import com.dev.quikkkk.modules.workout.repository.IMovementEvidenceRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogSetRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanExerciseRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutExecutionSessionRepository;
import com.dev.quikkkk.modules.workout.service.IWorkoutLogService;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import com.dev.quikkkk.modules.expansion.service.GamificationAwardService;
import com.dev.quikkkk.core.utils.PaginationUtils;
import com.dev.quikkkk.core.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_ASSIGNMENT_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.EXERCISE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.INVALID_ASSIGNMENT_STATUS;
import static com.dev.quikkkk.core.enums.ErrorCode.TRAINER_PROFILE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_LOG_ACCESS_DENIED;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_LOG_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.DUPLICATE_RESOURCE;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkoutLogServiceImpl implements IWorkoutLogService {
    private final IWorkoutLogRepository workoutLogRepository;
    private final IWorkoutLogSetRepository workoutLogSetRepository;
    private final IMovementEvidenceRepository movementEvidenceRepository;
    private final IWorkoutPlanExerciseRepository workoutPlanExerciseRepository;
    private final IWorkoutExecutionSessionRepository workoutExecutionSessionRepository;
    private final IExerciseRepository exerciseRepository;
    private final IClientWorkoutPlanRepository clientWorkoutPlanRepository;
    private final IExerciseRelationshipRepository exerciseRelationshipRepository;
    private final ITrainerProfileRepository trainerProfileRepository;
    private final WorkoutLogMapper workoutLogMapper;
    private final ClientProfileUtils clientProfileUtils;
    private final GamificationAwardService gamificationAwardService;

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "workoutLogs", allEntries = true),
            @CacheEvict(value = "lists", allEntries = true)
    })
    public WorkoutLogResponse createWorkoutLog(LogWorkoutRequest request) {
        Exercise exercise = exerciseRepository.findById(request.getExerciseId())
                .orElseThrow(() -> new BusinessException(EXERCISE_NOT_FOUND));
        ClientProfile client = clientProfileUtils.getCurrentClientProfile();
        String userId = SecurityUtils.getCurrentUserId();
        ClientWorkoutPlan activeWorkoutPlan = null;

        if (request.getClientWorkoutPlanId() != null) {
            activeWorkoutPlan = clientWorkoutPlanRepository.findById(request.getClientWorkoutPlanId())
                    .orElseThrow(() -> new BusinessException(CLIENT_ASSIGNMENT_NOT_FOUND));
            if (!activeWorkoutPlan.getClient().getId().equals(client.getId())) {
                throw new BusinessException(CLIENT_ASSIGNMENT_NOT_FOUND);
            }
            if (activeWorkoutPlan.getStatus() == com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus.COMPLETED
                    || activeWorkoutPlan.getStatus() == com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus.CANCELLED) {
                throw new BusinessException(INVALID_ASSIGNMENT_STATUS);
            }
            if (activeWorkoutPlan.getStartDate() != null && activeWorkoutPlan.getStartDate().isAfter(LocalDateTime.now())) {
                throw new BusinessException(INVALID_ASSIGNMENT_STATUS);
            }
        }

        WorkoutPlanExercise prescribedExercise = null;
        WorkoutExecutionSession executionSession = null;
        if (activeWorkoutPlan != null && request.getExecutionSessionId() != null && !request.getExecutionSessionId().isBlank()) {
            executionSession = workoutExecutionSessionRepository.findById(request.getExecutionSessionId())
                    .orElseThrow(() -> new BusinessException(WORKOUT_LOG_ACCESS_DENIED));
            if (!executionSession.getClientWorkoutPlan().getId().equals(activeWorkoutPlan.getId())
                    || (executionSession.getStatus() != com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus.ACTIVE
                    && executionSession.getStatus() != com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus.PAUSED)) {
                throw new BusinessException(WORKOUT_LOG_ACCESS_DENIED);
            }
        }
        if (activeWorkoutPlan != null) {
            if (request.getWorkoutPlanExerciseId() != null && !request.getWorkoutPlanExerciseId().isBlank()) {
                prescribedExercise = workoutPlanExerciseRepository.findById(request.getWorkoutPlanExerciseId())
                        .orElseThrow(() -> new BusinessException(WORKOUT_LOG_ACCESS_DENIED));
                if (!prescribedExercise.getWorkoutPlan().getId().equals(activeWorkoutPlan.getWorkoutPlan().getId())) {
                    throw new BusinessException(WORKOUT_LOG_ACCESS_DENIED);
                }

                boolean sameExercise = prescribedExercise.getExercise().getId().equals(exercise.getId());
                boolean approvedSubstitution = !sameExercise
                        && exerciseRelationshipRepository
                        .findBySourceExerciseIdAndTargetExerciseIdAndRelationshipType(
                                prescribedExercise.getExercise().getId(),
                                exercise.getId(),
                                com.dev.quikkkk.modules.workout.enums.ExerciseRelationshipType.SUBSTITUTE)
                        .isPresent();

                if (!sameExercise && !approvedSubstitution) {
                    throw new BusinessException(WORKOUT_LOG_ACCESS_DENIED);
                }
            } else {
                List<WorkoutPlanExercise> matches = workoutPlanExerciseRepository
                        .findByWorkoutPlanIdAndExerciseId(activeWorkoutPlan.getWorkoutPlan().getId(), exercise.getId());
                if (matches.isEmpty()) {
                    throw new BusinessException(WORKOUT_LOG_ACCESS_DENIED);
                }
                if (matches.size() == 1) prescribedExercise = matches.get(0);
            }
        }

        if (executionSession != null && prescribedExercise != null
                && workoutLogRepository.existsByExecutionSessionIdAndWorkoutPlanExerciseId(
                executionSession.getId(), prescribedExercise.getId())) {
            throw new BusinessException(DUPLICATE_RESOURCE);
        }

        WorkoutLog workoutLog = workoutLogMapper.toEntity(request, exercise, activeWorkoutPlan, prescribedExercise, userId);
        workoutLog.setExecutionSession(executionSession);
        try {
            workoutLogRepository.save(workoutLog);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            if (executionSession != null && prescribedExercise != null) {
                throw new BusinessException(DUPLICATE_RESOURCE);
            }
            throw ex;
        }

        saveSetDetails(workoutLog, request.getSets(), userId);
        saveMovementEvidence(workoutLog, request.getMovementEvidence(), exercise, executionSession, userId);
        gamificationAwardService.awardWorkout(client.getId(), workoutLog.getId());

        log.info("Workout log created: {} for client: {} with {} detailed sets",
                workoutLog.getId(), client.getId(), request.getSets() == null ? 0 : request.getSets().size());
        return workoutLogMapper.toResponse(workoutLog);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'workoutLogs:all' + #page + ':' + #size")
    public PageResponse<WorkoutLogResponse> getAllWorkoutLogs(int page, int size) {
        log.info("Admin fetching all workout logs, page: {}, size: {}", page, size);
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "workoutDate");
        Page<WorkoutLog> workoutLogPage = workoutLogRepository.findAll(pageable);
        return PaginationUtils.toPageResponse(workoutLogPage, workoutLogMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "workoutLogs", key = "'byId:' + #id + ':user:' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId()")
    public WorkoutLogResponse getWorkoutLogById(String id) {
        WorkoutLog workoutLog = getWorkoutLogByIdOrThrow(id);
        validateTrainerAccessToWorkoutLog(workoutLog);
        return workoutLogMapper.toResponse(workoutLog);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "workoutLogs", key = "'byId:' + #id + ':user:' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId()"),
            @CacheEvict(value = "lists", allEntries = true)
    })
    public WorkoutLogResponse updateWorkoutLogById(String id, UpdateLogWorkoutRequest request) {
        WorkoutLog workoutLog = getWorkoutLogByIdOrThrow(id);
        validateTrainerAccessToWorkoutLog(workoutLog);
        workoutLogMapper.update(request, workoutLog, SecurityUtils.getCurrentUserId());
        return workoutLogMapper.toResponse(workoutLog);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'workoutLogs:user:' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId() + ':' + #page + ':' + #size")
    public PageResponse<WorkoutLogResponse> getMyWorkoutLogs(int page, int size) {
        String currentUserId = SecurityUtils.getCurrentUserId();
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "workoutDate");
        Page<WorkoutLog> workoutLogPageable = workoutLogRepository.findAllByCreatedBy(currentUserId, pageable);
        return PaginationUtils.toPageResponse(workoutLogPageable, workoutLogMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'workoutLogs:assignment:' + #assignmentId + ':' + #page + ':' + #size + ':user:' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId()")
    public PageResponse<WorkoutLogResponse> getLogsByAssignment(String assignmentId, int page, int size) {
        ClientWorkoutPlan assignment = clientWorkoutPlanRepository.findById(assignmentId)
                .orElseThrow(() -> new BusinessException(CLIENT_ASSIGNMENT_NOT_FOUND));
        validateTrainerAccessToAssignment(assignment);
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "workoutDate");
        Page<WorkoutLog> workoutLogPage = workoutLogRepository.findByAssignmentId(assignmentId, pageable);
        return PaginationUtils.toPageResponse(workoutLogPage, workoutLogMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'workoutLogs:exercise:' + #exerciseId + ':' + #page + ':' + #size + ':' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId()")
    public PageResponse<WorkoutLogResponse> getLogsByExercise(String exerciseId, int page, int size) {
        exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new BusinessException(EXERCISE_NOT_FOUND));

        Pageable pageable = PaginationUtils.createPageRequest(page, size, "workoutDate");
        Page<WorkoutLog> workoutLogPage;
        if (SecurityUtils.isAdmin()) {
            workoutLogPage = workoutLogRepository.findByExerciseId(exerciseId, pageable);
        } else {
            TrainerProfile trainer = getCurrentTrainerProfile();
            workoutLogPage = workoutLogRepository.findByExerciseIdAndTrainerId(exerciseId, trainer.getId(), pageable);
        }
        return PaginationUtils.toPageResponse(workoutLogPage, workoutLogMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkoutPerformanceHistoryResponse> getPerformanceHistory(String assignmentId, String exerciseId, int limit) {
        if (limit < 1 || limit > 20) {
            throw new IllegalArgumentException("History limit must be between 1 and 20");
        }

        ClientWorkoutPlan assignment = clientWorkoutPlanRepository.findById(assignmentId)
                .orElseThrow(() -> new BusinessException(CLIENT_ASSIGNMENT_NOT_FOUND));

        validateHistoryAccess(assignment);

        exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new BusinessException(EXERCISE_NOT_FOUND));

        Page<WorkoutLog> page = workoutLogRepository.findByAssignmentIdAndExerciseId(
                assignmentId,
                exerciseId,
                PageRequest.of(0, limit)
        );

        List<WorkoutLog> logs = page.getContent();
        if (logs.isEmpty()) return List.of();

        List<String> logIds = logs.stream().map(WorkoutLog::getId).toList();
        Map<String, List<WorkoutLogSetResponse>> setsByLog = workoutLogSetRepository
                .findByWorkoutLogIdInOrderByWorkoutLogIdAscSetNumberAsc(logIds)
                .stream()
                .map(this::toSetResponse)
                .collect(Collectors.groupingBy(WorkoutLogSetResponse::getWorkoutLogId));

        return logs.stream()
                .map(log -> WorkoutPerformanceHistoryResponse.builder()
                        .log(workoutLogMapper.toResponse(log))
                        .sets(setsByLog.getOrDefault(log.getId(), List.of()))
                        .build())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'workoutLogs:dateRange:' + #from + ':' + #to + ':' + #page + ':' + #size + ':' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId()")
    public PageResponse<WorkoutLogResponse> getLogsByDateRange(LocalDate from, LocalDate to, int page, int size) {
        if (from == null || to == null || to.isBefore(from)) {
            throw new IllegalArgumentException("Invalid workout log date range");
        }
        LocalDateTime fromDateTime = from.atStartOfDay();
        LocalDateTime toDateTime = to.plusDays(1).atStartOfDay();
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "workoutDate");
        Page<WorkoutLog> workoutLogPage;

        if (SecurityUtils.isAdmin()) {
            workoutLogPage = workoutLogRepository.findByDateRangeForAdmin(fromDateTime, toDateTime, pageable);
        } else if (SecurityUtils.isTrainer()) {
            TrainerProfile trainer = getCurrentTrainerProfile();
            workoutLogPage = workoutLogRepository.findByDateRangeForTrainer(fromDateTime, toDateTime, trainer.getId(), pageable);
        } else {
            String userId = SecurityUtils.getCurrentUserId();
            workoutLogPage = workoutLogRepository.findByDateRangeAndUserId(fromDateTime, toDateTime, userId, pageable);
        }
        return PaginationUtils.toPageResponse(workoutLogPage, workoutLogMapper::toResponse);
    }

    private void saveMovementEvidence(WorkoutLog workoutLog, com.dev.quikkkk.modules.workout.dto.request.MovementEvidenceRequest request,
                                       Exercise exercise, WorkoutExecutionSession executionSession, String userId) {
        if (request == null) return;
        if (!exercise.getId().equals(request.getExerciseId())) {
            throw new BusinessException(WORKOUT_LOG_ACCESS_DENIED);
        }
        if (request.getSchemaVersion() != 1
                || !"browser-pose".equals(request.getSource())
                || Boolean.TRUE.equals(request.getRawVideoPersisted())
                || Boolean.TRUE.equals(request.getRawFramesPersisted())
                || request.getQuality() == null
                || !Set.of("LOW", "FAIR", "GOOD", "EXCELLENT").contains(request.getQuality())) {
            throw new IllegalArgumentException("Invalid movement evidence contract");
        }
        if (request.getWeekNumber() != null && request.getWeekNumber() < 1) {
            throw new IllegalArgumentException("Movement evidence week number must be positive");
        }
        if (request.getSessionNumber() != null && request.getSessionNumber() < 1) {
            throw new IllegalArgumentException("Movement evidence session number must be positive");
        }
        final LocalDateTime capturedAt;
        try {
            capturedAt = OffsetDateTime.parse(request.getCapturedAt()).toLocalDateTime();
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Movement evidence timestamp must be ISO-8601", ex);
        }
        MovementEvidence evidence = new MovementEvidence();
        evidence.setWorkoutLog(workoutLog);
        evidence.setExercise(exercise);
        evidence.setExecutionSession(executionSession);
        evidence.setSchemaVersion(request.getSchemaVersion());
        evidence.setCapturedAt(capturedAt);
        evidence.setRepetitions(request.getRepetitions());
        evidence.setRomDegrees(request.getRomDegrees());
        evidence.setAverageRepDurationMs(request.getAverageRepDurationMs());
        evidence.setTempoConcentricMs(request.getTempoConcentricMs());
        evidence.setTempoEccentricMs(request.getTempoEccentricMs());
        evidence.setAsymmetryPercent(request.getAsymmetryPercent());
        evidence.setConfidence(request.getConfidence());
        evidence.setSampleCount(request.getSampleCount());
        evidence.setValidSampleRatio(request.getValidSampleRatio());
        evidence.setQuality(request.getQuality());
        evidence.setSource("browser-pose");
        evidence.setRawVideoPersisted(false);
        evidence.setRawFramesPersisted(false);
        evidence.setWeekNumber(request.getWeekNumber());
        evidence.setSessionNumber(request.getSessionNumber());
        evidence.setCreatedBy(userId);
        movementEvidenceRepository.save(evidence);
        workoutLog.setMovementEvidence(evidence);
    }

    private void saveSetDetails(WorkoutLog workoutLog, List<CreateWorkoutLogSetRequest> requests, String userId) {
        if (requests == null || requests.isEmpty()) return;

        Set<Integer> numbers = new HashSet<>();
        for (CreateWorkoutLogSetRequest request : requests) {
            if (request.getSetNumber() == null || !numbers.add(request.getSetNumber())) {
                throw new IllegalArgumentException("Each workout set must have a unique set number");
            }
        }

        List<WorkoutLogSet> entities = requests.stream().map(request -> {
            WorkoutLogSet set = new WorkoutLogSet();
            set.setWorkoutLog(workoutLog);
            set.setSetNumber(request.getSetNumber());
            set.setRepsCompleted(request.getRepsCompleted());
            set.setWeightUsed(request.getWeightUsed());
            set.setDurationSeconds(request.getDurationSeconds());
            set.setRpe(request.getRpe());
            set.setRir(request.getRir());
            set.setNotes(request.getNotes());
            set.setCreatedBy(userId);
            return set;
        }).toList();

        workoutLogSetRepository.saveAll(entities);
    }

    private WorkoutLogSetResponse toSetResponse(WorkoutLogSet set) {
        return WorkoutLogSetResponse.builder()
                .id(set.getId())
                .workoutLogId(set.getWorkoutLog().getId())
                .setNumber(set.getSetNumber())
                .repsCompleted(set.getRepsCompleted())
                .weightUsed(set.getWeightUsed())
                .durationSeconds(set.getDurationSeconds())
                .rpe(set.getRpe())
                .rir(set.getRir())
                .notes(set.getNotes())
                .build();
    }

    private void validateHistoryAccess(ClientWorkoutPlan assignment) {
        if (SecurityUtils.isAdmin()) return;

        if (SecurityUtils.isClient()) {
            String currentUserId = SecurityUtils.getCurrentUserId();
            if (assignment.getClient() != null
                    && assignment.getClient().getUser() != null
                    && currentUserId.equals(assignment.getClient().getUser().getId())) {
                return;
            }
            throw new BusinessException(WORKOUT_LOG_ACCESS_DENIED);
        }

        validateTrainerAccessToAssignment(assignment);
    }

    private TrainerProfile getCurrentTrainerProfile() {
        String userId = SecurityUtils.getCurrentUserId();
        return trainerProfileRepository.findTrainerProfileByUserId(userId)
                .orElseThrow(() -> new BusinessException(TRAINER_PROFILE_NOT_FOUND));
    }

    private WorkoutLog getWorkoutLogByIdOrThrow(String id) {
        return workoutLogRepository.findById(id)
                .orElseThrow(() -> new BusinessException(WORKOUT_LOG_NOT_FOUND));
    }

    private void validateTrainerAccessToWorkoutLog(WorkoutLog workoutLog) {
        if (!SecurityUtils.isTrainer()) return;
        if (workoutLog.getClientWorkoutPlan() == null) throw new BusinessException(WORKOUT_LOG_ACCESS_DENIED);
        TrainerProfile trainer = getCurrentTrainerProfile();
        String logTrainerId = workoutLog.getClientWorkoutPlan().getWorkoutPlan().getTrainer().getId();
        if (!logTrainerId.equals(trainer.getId())) throw new BusinessException(WORKOUT_LOG_ACCESS_DENIED);
    }

    private void validateTrainerAccessToAssignment(ClientWorkoutPlan assignment) {
        if (!SecurityUtils.isTrainer()) return;
        TrainerProfile trainer = getCurrentTrainerProfile();
        String assignmentTrainerId = assignment.getWorkoutPlan().getTrainer().getId();
        if (!assignmentTrainerId.equals(trainer.getId())) throw new BusinessException(WORKOUT_LOG_ACCESS_DENIED);
    }
}
