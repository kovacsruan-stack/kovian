package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.modules.workout.dto.request.AssignWorkoutPlanRequest;
import com.dev.quikkkk.modules.workout.dto.response.ClientWorkoutPlanResponse;
import com.dev.quikkkk.modules.workout.dto.response.EffectiveWorkoutPlanExerciseResponse;
import com.dev.quikkkk.modules.workout.dto.response.ProgramQueueResponse;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanNode;
import com.dev.quikkkk.modules.workout.entity.WorkoutProgressionRule;
import com.dev.quikkkk.modules.workout.enums.WorkoutPlanNodeType;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.workout.mapper.ClientWorkoutPlanMapper;
import com.dev.quikkkk.modules.workout.mapper.WorkoutPlanExerciseMapper;
import com.dev.quikkkk.core.mapper.MessageMapper;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanExerciseRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanNodeRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutProgressionRuleRepository;
import com.dev.quikkkk.modules.workout.service.IClientWorkoutPlanService;
import com.dev.quikkkk.modules.ai.service.AIProgramGovernanceService;
import com.dev.quikkkk.modules.storage.repository.ExerciseMediaRepository;
import com.dev.quikkkk.modules.storage.service.ObjectStorageService;
import com.dev.quikkkk.modules.workout.dto.response.ExerciseMediaResponse;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import com.dev.quikkkk.core.utils.PaginationUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_ASSIGNMENT_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_DEACTIVATED;
import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_PROFILE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.VALIDATION_ERROR;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_DEACTIVATED;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_FORBIDDEN;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_NOT_FOUND;

@Service
@RequiredArgsConstructor
@Slf4j
public class ClientWorkoutPlanServiceImpl implements IClientWorkoutPlanService {
    private final IClientWorkoutPlanRepository clientWorkoutPlanRepository;
    private final IClientProfileRepository clientProfileRepository;
    private final IWorkoutPlanRepository workoutPlanRepository;
    private final IWorkoutPlanExerciseRepository workoutPlanExerciseRepository;
    private final IWorkoutPlanNodeRepository workoutPlanNodeRepository;
    private final IWorkoutProgressionRuleRepository workoutProgressionRuleRepository;
    private final ClientWorkoutPlanMapper clientWorkoutPlanMapper;
    private final WorkoutPlanExerciseMapper workoutPlanExerciseMapper;
    private final MessageMapper messageMapper;
    private final ClientProfileUtils clientProfileUtils;
    private final SecurityUtils securityUtils;
    private final TrainerClientAccessPolicy trainerClientAccessPolicy;
    private final ExerciseMediaRepository exerciseMediaRepository;
    private final ObjectStorageService objectStorageService;
    private final AIProgramGovernanceService aiProgramGovernanceService;

    @Override
    @Transactional
    public ClientWorkoutPlanResponse assignPlanToClient(AssignWorkoutPlanRequest request, String workoutPlanId) {
        WorkoutPlan plan = workoutPlanRepository.findById(workoutPlanId)
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_NOT_FOUND));
        validatePlanAccess(plan);
        if (!plan.isActive()) throw new BusinessException(WORKOUT_PLAN_DEACTIVATED);
        if (aiProgramGovernanceService.isAIProgramPublication(workoutPlanId)) {
            aiProgramGovernanceService.assertActivationAuthorized(workoutPlanId);
        }

        ClientProfile client = clientProfileRepository.findByIdForUpdate(request.getClientId())
                .orElseThrow(() -> new BusinessException(CLIENT_PROFILE_NOT_FOUND));
        if (!client.isActive()) throw new BusinessException(CLIENT_PROFILE_DEACTIVATED);
        validateClientAssignmentAccess(client);

        ClientWorkoutPlan clientWorkoutPlan = clientWorkoutPlanMapper.toEntity(request, plan, client);
        if (clientWorkoutPlan.getStartDate() != null
                && clientWorkoutPlan.getEndDate() == null
                && plan.getDurationWeeks() != null
                && plan.getDurationWeeks() > 0) {
            clientWorkoutPlan.setEndDate(clientWorkoutPlan.getStartDate().plusWeeks(plan.getDurationWeeks()));
        }
        if (clientWorkoutPlan.getStartDate() != null && clientWorkoutPlan.getEndDate() != null
                && !clientWorkoutPlan.getEndDate().isAfter(clientWorkoutPlan.getStartDate())) {
            throw new BusinessException(VALIDATION_ERROR);
        }
        if (clientWorkoutPlan.getStartDate() != null && clientWorkoutPlan.getEndDate() != null
                && clientWorkoutPlanRepository.existsOverlappingAssignment(
                        client.getId(), clientWorkoutPlan.getStartDate(), clientWorkoutPlan.getEndDate())) {
            throw new BusinessException(VALIDATION_ERROR);
        }
        if (clientWorkoutPlan.getAssignedDate() == null) clientWorkoutPlan.setAssignedDate(LocalDateTime.now());
        clientWorkoutPlanRepository.save(clientWorkoutPlan);
        return clientWorkoutPlanMapper.toResponse(clientWorkoutPlan);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ClientWorkoutPlanResponse> getAssignedPlans(int page, int size) {
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "createdDate");
        Page<ClientWorkoutPlan> pageData = SecurityUtils.isAdmin()
                ? clientWorkoutPlanRepository.getAllAssignedPlans(pageable)
                : clientWorkoutPlanRepository.getAllAssignedPlansByTrainerUserId(SecurityUtils.getCurrentUserId(), pageable);
        return PaginationUtils.toPageResponse(pageData, clientWorkoutPlanMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ClientWorkoutPlanResponse getAssignedPlanById(String assignedPlanId) {
        ClientWorkoutPlan assignment = clientWorkoutPlanRepository.findById(assignedPlanId)
                .orElseThrow(() -> new BusinessException(CLIENT_ASSIGNMENT_NOT_FOUND));
        validateAssignmentAccess(assignment);
        return clientWorkoutPlanMapper.toResponse(assignment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientWorkoutPlanResponse> getMyAssignments() {
        ClientProfile profile = clientProfileUtils.getCurrentClientProfile();
        return clientWorkoutPlanRepository.findByClientId(profile.getId()).stream()
                .map(clientWorkoutPlanMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClientWorkoutPlanResponse> getMyActiveAssignments() {
        ClientProfile profile = clientProfileUtils.getCurrentClientProfile();
        return clientWorkoutPlanRepository.findByClientIdAndActiveTrue(profile.getId()).stream()
                .map(clientWorkoutPlanMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ClientWorkoutPlanResponse getMyAssignmentById(String assignmentId) {
        ClientProfile profile = clientProfileUtils.getCurrentClientProfile();
        return clientWorkoutPlanRepository.findAssignmentByClientIdAndAssignmentId(profile.getId(), assignmentId)
                .map(clientWorkoutPlanMapper::toResponse)
                .orElseThrow(() -> new BusinessException(CLIENT_ASSIGNMENT_NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EffectiveWorkoutPlanExerciseResponse> getAssignmentPrescription(
            String assignmentId, Integer weekNumber, Integer sessionNumber) {
        ClientWorkoutPlan assignment = getAssignmentOrThrow(assignmentId);
        validateAssignmentAccess(assignment);

        WorkoutPlan plan = assignment.getWorkoutPlan();
        int resolvedWeek = resolveWeekNumber(assignment, weekNumber);
        List<WorkoutPlanExercise> exercises = workoutPlanExerciseRepository
                .findByWorkoutPlanIdOrderByDayNumberAscOrderIndexAsc(plan.getId());

        if (sessionNumber != null) {
            if (sessionNumber < 1
                    || (plan.getSessionsPerWeek() != null && sessionNumber > plan.getSessionsPerWeek())) {
                throw new BusinessException(VALIDATION_ERROR);
            }

            Optional<WorkoutPlanNode> session = workoutPlanNodeRepository
                    .findFirstByWorkoutPlanIdAndNodeTypeAndWeekNumberAndSessionNumber(
                            plan.getId(), WorkoutPlanNodeType.SESSION, resolvedWeek, sessionNumber);

            if (session.isPresent()) {
                String sessionId = session.get().getId();
                exercises = exercises.stream()
                        .filter(exercise -> exercise.getStructureNode() != null
                                && sessionId.equals(exercise.getStructureNode().getId()))
                        .sorted(Comparator.comparing(WorkoutPlanExercise::getOrderIndex))
                        .toList();
            } else if (workoutPlanNodeRepository.existsByWorkoutPlanIdAndNodeTypeAndWeekNumber(
                    plan.getId(), WorkoutPlanNodeType.SESSION, resolvedWeek)) {
                exercises = List.of();
            } else {
                exercises = exercises.stream()
                        .filter(exercise -> exercise.getStructureNode() == null
                                && sessionNumber.equals(exercise.getDayNumber()))
                        .sorted(Comparator.comparing(WorkoutPlanExercise::getOrderIndex))
                        .toList();
            }
        }

        if (exercises.isEmpty()) return List.of();

        List<String> exerciseIds = exercises.stream().map(WorkoutPlanExercise::getId).toList();
        Map<String, WorkoutProgressionRule> rulesByExercise = workoutProgressionRuleRepository
                .findByWorkoutPlanExerciseIdInAndWeekNumber(exerciseIds, resolvedWeek)
                .stream()
                .collect(Collectors.toMap(rule -> rule.getWorkoutPlanExercise().getId(), Function.identity()));

        return exercises.stream()
                .map(exercise -> toEffectiveResponse(exercise, resolvedWeek, rulesByExercise.get(exercise.getId())))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProgramQueueResponse getClientProgramQueue(String clientId) {
        if (!SecurityUtils.isAdmin()) {
            List<ClientWorkoutPlan> assignments = clientWorkoutPlanRepository
                    .findByClientIdAndTrainerUserIdOrderByStartDateAsc(clientId, SecurityUtils.getCurrentUserId());
            return buildQueue(assignments);
        }
        return buildQueue(clientWorkoutPlanRepository.findByClientId(clientId));
    }

    @Override
    @Transactional(readOnly = true)
    public ProgramQueueResponse getMyProgramQueue() {
        ClientProfile profile = clientProfileUtils.getCurrentClientProfile();
        return buildQueue(clientWorkoutPlanRepository.findByClientId(profile.getId()));
    }

    @Override
    @Transactional
    public MessageResponse startAssignment(String assignmentId) {
        ClientWorkoutPlan assignment = getAssignmentForUpdateOrThrow(assignmentId);
        validateAssignmentAccess(assignment);
        assignment.start();
        return messageMapper.message("Assignment started");
    }

    @Override
    @Transactional
    public MessageResponse completeAssignment(String assignmentId) {
        ClientWorkoutPlan assignment = getAssignmentForUpdateOrThrow(assignmentId);
        validateAssignmentAccess(assignment);
        assignment.complete();
        return messageMapper.message("Assignment completed");
    }

    @Override
    @Transactional
    public MessageResponse cancelAssignment(String assignmentId) {
        ClientWorkoutPlan assignment = getAssignmentForUpdateOrThrow(assignmentId);
        validateAssignmentAccess(assignment);
        assignment.cancel();
        return messageMapper.message("Assignment cancelled");
    }

    private EffectiveWorkoutPlanExerciseResponse toEffectiveResponse(
            WorkoutPlanExercise exercise, int weekNumber, WorkoutProgressionRule rule) {
        var base = workoutPlanExerciseMapper.toResponse(exercise);
        return EffectiveWorkoutPlanExerciseResponse.builder()
                .basePrescription(base)
                .weekNumber(weekNumber)
                .progressionApplied(rule != null)
                .progressionRuleId(rule == null ? null : rule.getId())
                .effectiveSets(base.getSets())
                .effectiveReps(base.getReps())
                .effectiveMinReps(firstNonNull(rule == null ? null : rule.getMinReps(), base.getMinReps()))
                .effectiveMaxReps(firstNonNull(rule == null ? null : rule.getMaxReps(), base.getMaxReps()))
                .effectiveDurationSeconds(base.getDurationSeconds())
                .effectiveRestSeconds(base.getRestSeconds())
                .effectiveTargetLoadKg(rule == null || rule.getTargetLoadKg() == null ? base.getTargetLoadKg() : rule.getTargetLoadKg())
                .effectiveTargetRpe(rule == null || rule.getTargetRpe() == null ? base.getTargetRpe() : rule.getTargetRpe())
                .effectiveTargetRir(rule == null || rule.getTargetRir() == null ? base.getTargetRir() : rule.getTargetRir())
                .effectiveProgressionValue(rule == null || rule.getProgressionValue() == null ? base.getProgressionValue() : rule.getProgressionValue())
                .effectiveProgressionStrategy(rule == null || rule.getProgressionStrategy() == null ? base.getProgressionStrategy() : rule.getProgressionStrategy())
                .effectiveNotes(rule == null || rule.getNotes() == null ? base.getNotes() : rule.getNotes())
                .media(exerciseMediaRepository.findByExerciseIdOrderBySortOrderAscIdAsc(exercise.getExercise().getId()).stream().map(this::toMediaResponse).toList())
                .build();
    }

    private ExerciseMediaResponse toMediaResponse(com.dev.quikkkk.modules.storage.entity.ExerciseMedia media) {
        String url = null;
        try {
            url = objectStorageService.presignDownload(media.getStorageObjectId(), SecurityUtils.currentUser());
        } catch (RuntimeException ignored) {
            log.debug("Exercise media unavailable: {}", media.getId());
        }
        return ExerciseMediaResponse.builder().id(media.getId()).mediaType(media.getMediaType())
                .title(media.getTitle()).sortOrder(media.getSortOrder()).primary(media.isPrimary()).url(url).build();
    }

    private Integer firstNonNull(Integer first, Integer second) {
        return first != null ? first : second;
    }

    private int resolveWeekNumber(ClientWorkoutPlan assignment, Integer requestedWeek) {
        int duration = assignment.getWorkoutPlan().getDurationWeeks() == null
                ? 1 : Math.max(1, assignment.getWorkoutPlan().getDurationWeeks());
        if (requestedWeek != null) {
            if (requestedWeek < 1 || requestedWeek > duration) throw new BusinessException(VALIDATION_ERROR);
            return requestedWeek;
        }
        LocalDateTime start = assignment.getStartDate();
        if (start == null || start.isAfter(LocalDateTime.now())) return 1;
        long elapsedDays = Math.max(0, ChronoUnit.DAYS.between(start.toLocalDate(), LocalDateTime.now().toLocalDate()));
        return Math.min(duration, (int) (elapsedDays / 7) + 1);
    }

    private ProgramQueueResponse buildQueue(List<ClientWorkoutPlan> assignments) {
        LocalDateTime now = LocalDateTime.now();
        List<ClientWorkoutPlan> sorted = assignments.stream()
                .sorted(Comparator.comparing(ClientWorkoutPlan::getStartDate,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        ClientWorkoutPlan current = null;
        List<ClientWorkoutPlan> upcoming = new ArrayList<>();
        List<ClientWorkoutPlan> history = new ArrayList<>();

        for (ClientWorkoutPlan assignment : sorted) {
            LocalDateTime start = assignment.getStartDate();
            LocalDateTime end = assignment.getEndDate();
            boolean ended = end != null && !end.isAfter(now);
            boolean scheduledForFuture = start != null && start.isAfter(now);
            boolean activeLifecycle = assignment.getStatus() != com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus.COMPLETED
                    && assignment.getStatus() != com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus.CANCELLED;

            if (!ended && !scheduledForFuture && activeLifecycle) {
                if (current == null) current = assignment;
                else history.add(assignment);
            } else if (scheduledForFuture && activeLifecycle) {
                upcoming.add(assignment);
            } else {
                history.add(assignment);
            }
        }

        return ProgramQueueResponse.builder()
                .current(current == null ? null : clientWorkoutPlanMapper.toResponse(current))
                .upcoming(upcoming.stream().map(clientWorkoutPlanMapper::toResponse).toList())
                .history(history.stream().map(clientWorkoutPlanMapper::toResponse).toList())
                .build();
    }

    private void validatePlanAccess(WorkoutPlan plan) {
        if (SecurityUtils.isAdmin()) return;
        if (!plan.getTrainer().getUser().getId().equals(SecurityUtils.getCurrentUserId())) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }
    }

    private void validateClientAssignmentAccess(ClientProfile client) {
        if (SecurityUtils.isAdmin()) return;
        if (!SecurityUtils.isTrainer() || !trainerClientAccessPolicy.hasOperationalAccess(SecurityUtils.getCurrentUserId(), client.getId())) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }
    }

    private void validateAssignmentAccess(ClientWorkoutPlan assignment) {
        if (SecurityUtils.isAdmin()) return;

        String currentUserId = SecurityUtils.getCurrentUserId();
        if (assignment.getWorkoutPlan().getTrainer().getUser().getId().equals(currentUserId)) return;

        if (SecurityUtils.isClient()
                && assignment.getClient() != null
                && assignment.getClient().getUser() != null
                && currentUserId.equals(assignment.getClient().getUser().getId())) {
            return;
        }

        throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
    }

    private ClientWorkoutPlan getAssignmentOrThrow(String assignmentId) {
        return clientWorkoutPlanRepository.findById(assignmentId)
                .orElseThrow(() -> new BusinessException(CLIENT_ASSIGNMENT_NOT_FOUND));
    }

    private ClientWorkoutPlan getAssignmentForUpdateOrThrow(String assignmentId) {
        return clientWorkoutPlanRepository.findByIdForUpdate(assignmentId)
                .orElseThrow(() -> new BusinessException(CLIENT_ASSIGNMENT_NOT_FOUND));
    }
}