package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.modules.workout.dto.request.CreateWorkoutPlanRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdateWorkoutPlanRequest;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanResponse;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanNode;
import com.dev.quikkkk.modules.workout.entity.WorkoutProgressionRule;
import com.dev.quikkkk.modules.workout.enums.DifficultyLevel;
import com.dev.quikkkk.modules.workout.enums.WorkoutPlanNodeType;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanPublicationValidationResponse;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.mapper.MessageMapper;
import com.dev.quikkkk.modules.workout.mapper.WorkoutPlanMapper;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanExerciseRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanNodeRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutProgressionRuleRepository;
import com.dev.quikkkk.modules.workout.service.IWorkoutPlanService;
import com.dev.quikkkk.modules.ai.service.AIProgramGovernanceService;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.dev.quikkkk.core.enums.ErrorCode.TRAINER_PROFILE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_ALREADY_ACTIVATED;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_ALREADY_DEACTIVATED;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_DEACTIVATED;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_FORBIDDEN;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_NOT_FOUND;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkoutPlanServiceImpl implements IWorkoutPlanService {
    private final IWorkoutPlanRepository workoutPlanRepository;
    private final IClientWorkoutPlanRepository clientWorkoutPlanRepository;
    private final ITrainerProfileRepository trainerProfileRepository;
    private final IWorkoutPlanExerciseRepository workoutPlanExerciseRepository;
    private final IWorkoutPlanNodeRepository workoutPlanNodeRepository;
    private final IWorkoutProgressionRuleRepository workoutProgressionRuleRepository;
    private final WorkoutPlanMapper workoutPlanMapper;
    private final MessageMapper messageMapper;
    private final AIProgramGovernanceService aiProgramGovernanceService;

    @Override
    @Transactional
    @CacheEvict(value = "lists", allEntries = true)
    public WorkoutPlanResponse createWorkoutPlan(CreateWorkoutPlanRequest request) {
        TrainerProfile trainer = getTrainerProfile();
        WorkoutPlan plan = workoutPlanMapper.toEntity(request, trainer);
        workoutPlanRepository.save(plan);
        return workoutPlanMapper.toResponse(plan);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'workoutPlans:difficulty:' + #difficulty + ':' + #page + ':' + #size")
    public PageResponse<WorkoutPlanResponse> getAllWorkoutPlans(int page, int size, DifficultyLevel difficulty) {
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "createdDate");
        Page<WorkoutPlan> workoutPlanPage = workoutPlanRepository.findWorkoutPlanByDifficulty(pageable, difficulty);
        return PaginationUtils.toPageResponse(workoutPlanPage, workoutPlanMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "workoutPlans", key = "'byId:' + #workoutPlanId + ':user:' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId() + ':roles:' + T(com.dev.quikkkk.core.utils.SecurityUtils).currentUser().roles()")
    public WorkoutPlanResponse getWorkoutPlanById(String workoutPlanId) {
        WorkoutPlan plan = findWorkoutPlanById(workoutPlanId);
        validateReadAccess(plan);
        return workoutPlanMapper.toResponse(plan);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "workoutPlans", allEntries = true),
            @CacheEvict(value = "lists", allEntries = true)
    })
    public WorkoutPlanResponse updateWorkoutById(String workoutPlanId, UpdateWorkoutPlanRequest request) {
        WorkoutPlan plan = findWorkoutPlanById(workoutPlanId);
        validatePlanOwnership(plan);
        if (!plan.isActive()) throw new BusinessException(WORKOUT_PLAN_DEACTIVATED);
        workoutPlanMapper.update(request, plan);
        return workoutPlanMapper.toResponse(plan);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "workoutPlans", allEntries = true),
            @CacheEvict(value = "lists", allEntries = true)
    })
    public WorkoutPlanResponse duplicateWorkoutPlan(String workoutPlanId, String name) {
        TrainerProfile trainer = getTrainerProfile();
        WorkoutPlan source = findWorkoutPlanById(workoutPlanId);
        if (!source.getTrainer().getId().equals(trainer.getId())) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);

        String userId = SecurityUtils.getCurrentUserId();
        WorkoutPlan copy = new WorkoutPlan();
        copy.setName(resolveDuplicatedName(source.getName(), name));
        copy.setDescription(source.getDescription());
        copy.setDifficultyLevel(source.getDifficultyLevel());
        copy.setDurationWeeks(source.getDurationWeeks());
        copy.setSessionsPerWeek(source.getSessionsPerWeek());
        copy.setActive(false);
        copy.setTrainer(trainer);
        copy.setCreatedBy(userId);
        workoutPlanRepository.save(copy);

        List<WorkoutPlanNode> sourceNodes = workoutPlanNodeRepository.findByWorkoutPlanIdOrderByOrderIndexAsc(source.getId());
        Map<String, WorkoutPlanNode> nodeCopies = new HashMap<>();
        for (WorkoutPlanNode sourceNode : sourceNodes) {
            WorkoutPlanNode node = new WorkoutPlanNode();
            node.setWorkoutPlan(copy);
            node.setNodeType(sourceNode.getNodeType());
            node.setName(sourceNode.getName());
            node.setDescription(sourceNode.getDescription());
            node.setOrderIndex(sourceNode.getOrderIndex());
            node.setWeekNumber(sourceNode.getWeekNumber());
            node.setSessionNumber(sourceNode.getSessionNumber());
            node.setCreatedBy(userId);
            nodeCopies.put(sourceNode.getId(), node);
        }
        for (WorkoutPlanNode sourceNode : sourceNodes) {
            WorkoutPlanNode node = nodeCopies.get(sourceNode.getId());
            if (sourceNode.getParent() != null) {
                WorkoutPlanNode parent = nodeCopies.get(sourceNode.getParent().getId());
                if (parent == null) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
                node.setParent(parent);
            }
        }
        workoutPlanNodeRepository.saveAll(nodeCopies.values());

        List<WorkoutPlanExercise> sourceExercises = workoutPlanExerciseRepository.findByWorkoutPlanIdOrderByDayNumberAscOrderIndexAsc(source.getId());
        Map<String, WorkoutPlanExercise> exerciseCopies = new HashMap<>();
        for (WorkoutPlanExercise sourceExercise : sourceExercises) {
            Exercise exercise = sourceExercise.getExercise();
            WorkoutPlanExercise copyExercise = WorkoutPlanExercise.builder()
                    .workoutPlan(copy)
                    .exercise(exercise)
                    .structureNode(sourceExercise.getStructureNode() == null ? null : nodeCopies.get(sourceExercise.getStructureNode().getId()))
                    .dayNumber(sourceExercise.getDayNumber())
                    .orderIndex(sourceExercise.getOrderIndex())
                    .sets(sourceExercise.getSets())
                    .reps(sourceExercise.getReps())
                    .minReps(sourceExercise.getMinReps())
                    .maxReps(sourceExercise.getMaxReps())
                    .durationSeconds(sourceExercise.getDurationSeconds())
                    .restSeconds(sourceExercise.getRestSeconds())
                    .targetLoadKg(sourceExercise.getTargetLoadKg())
                    .targetRpe(sourceExercise.getTargetRpe())
                    .targetRir(sourceExercise.getTargetRir())
                    .progressionValue(sourceExercise.getProgressionValue())
                    .progressionStrategy(sourceExercise.getProgressionStrategy())
                    .tempo(sourceExercise.getTempo())
                    .technique(sourceExercise.getTechnique())
                    .notes(sourceExercise.getNotes())
                    .createdBy(userId)
                    .build();
            workoutPlanExerciseRepository.save(copyExercise);
            copy.getExercises().add(copyExercise);
            exerciseCopies.put(sourceExercise.getId(), copyExercise);
        }

        if (!sourceExercises.isEmpty()) {
            List<WorkoutProgressionRule> sourceRules = workoutProgressionRuleRepository
                    .findByWorkoutPlanExerciseIdIn(sourceExercises.stream().map(WorkoutPlanExercise::getId).toList());
            List<WorkoutProgressionRule> copiedRules = sourceRules.stream()
                    .map(sourceRule -> copyProgressionRule(sourceRule, exerciseCopies.get(sourceRule.getWorkoutPlanExercise().getId()), userId))
                    .toList();
            workoutProgressionRuleRepository.saveAll(copiedRules);
        }

        return workoutPlanMapper.toResponse(copy);
    }

    private WorkoutProgressionRule copyProgressionRule(WorkoutProgressionRule sourceRule, WorkoutPlanExercise targetExercise, String userId) {
        if (targetExercise == null) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        WorkoutProgressionRule copy = new WorkoutProgressionRule();
        copy.setWorkoutPlanExercise(targetExercise);
        copy.setWeekNumber(sourceRule.getWeekNumber());
        copy.setTargetLoadKg(sourceRule.getTargetLoadKg());
        copy.setMinReps(sourceRule.getMinReps());
        copy.setMaxReps(sourceRule.getMaxReps());
        copy.setTargetRpe(sourceRule.getTargetRpe());
        copy.setTargetRir(sourceRule.getTargetRir());
        copy.setProgressionValue(sourceRule.getProgressionValue());
        copy.setProgressionStrategy(sourceRule.getProgressionStrategy());
        copy.setNotes(sourceRule.getNotes());
        copy.setCreatedBy(userId);
        copy.setLastModifiedBy(userId);
        return copy;
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'workoutPlans:trainer:' + T(com.dev.quikkkk.core.utils.SecurityUtils).getCurrentUserId() + ':' + #page + ':' + #size")
    public PageResponse<WorkoutPlanResponse> getMyPlans(int page, int size) {
        TrainerProfile trainer = getTrainerProfile();
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "createdDate");
        Page<WorkoutPlan> workoutPlanPage = workoutPlanRepository.findWorkoutPlansByTrainerId(pageable, trainer.getId());
        return PaginationUtils.toPageResponse(workoutPlanPage, workoutPlanMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "lists", key = "'workoutPlans:trainer:' + #trainerId + ':' + #page + ':' + #size")
    public PageResponse<WorkoutPlanResponse> getTrainerPlans(int page, int size, String trainerId) {
        TrainerProfile trainer = trainerProfileRepository.findById(trainerId).orElseThrow(() -> new BusinessException(TRAINER_PROFILE_NOT_FOUND));
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "createdDate");
        Page<WorkoutPlan> workoutPlanPage = workoutPlanRepository.findWorkoutPlansByTrainerId(pageable, trainer.getId());
        return PaginationUtils.toPageResponse(workoutPlanPage, workoutPlanMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public WorkoutPlanPublicationValidationResponse validateForPublication(String workoutPlanId) {
        WorkoutPlan plan = findWorkoutPlanById(workoutPlanId);
        validatePlanOwnership(plan);

        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        if (plan.getName() == null || plan.getName().isBlank()) errors.add("O programa precisa ter um nome.");
        if (plan.getDifficultyLevel() == null) errors.add("Defina o nÃ­vel de dificuldade do programa.");
        if (plan.getDurationWeeks() == null || plan.getDurationWeeks() < 1) errors.add("Defina uma duraÃ§Ã£o de pelo menos 1 semana.");
        if (plan.getSessionsPerWeek() == null || plan.getSessionsPerWeek() < 1) errors.add("Defina pelo menos 1 sessÃ£o por semana.");

        List<WorkoutPlanNode> nodes = workoutPlanNodeRepository.findByWorkoutPlanIdOrderByOrderIndexAsc(plan.getId());
        List<WorkoutPlanNode> mesocycles = nodes.stream()
                .filter(n -> n.getNodeType() == WorkoutPlanNodeType.MESOCYCLE)
                .toList();
        List<WorkoutPlanNode> weeks = nodes.stream()
                .filter(n -> n.getNodeType() == WorkoutPlanNodeType.WEEK)
                .toList();
        List<WorkoutPlanNode> sessions = nodes.stream()
                .filter(n -> n.getNodeType() == WorkoutPlanNodeType.SESSION)
                .toList();

        if (mesocycles.isEmpty()) errors.add("Crie pelo menos um mesociclo.");
        if (weeks.isEmpty()) errors.add("Crie pelo menos uma semana.");
        if (sessions.isEmpty()) errors.add("Crie pelo menos uma sessÃ£o.");

        Set<Integer> weekNumbers = new HashSet<>();
        for (WorkoutPlanNode week : weeks) {
            if (week.getParent() == null || week.getParent().getNodeType() != WorkoutPlanNodeType.MESOCYCLE) {
                errors.add("Toda semana precisa pertencer a um mesociclo.");
            }
            if (week.getWeekNumber() == null || week.getWeekNumber() < 1 || !weekNumbers.add(week.getWeekNumber())) {
                errors.add("As semanas precisam possuir nÃºmeros Ãºnicos e vÃ¡lidos.");
            }
        }

        Set<String> sessionKeys = new HashSet<>();
        for (WorkoutPlanNode session : sessions) {
            if (session.getParent() == null || session.getParent().getNodeType() != WorkoutPlanNodeType.WEEK) {
                errors.add("Toda sessÃ£o precisa pertencer a uma semana.");
            }
            if (session.getWeekNumber() == null || session.getSessionNumber() == null
                    || session.getWeekNumber() < 1 || session.getSessionNumber() < 1
                    || !sessionKeys.add(session.getWeekNumber() + ":" + session.getSessionNumber())) {
                errors.add("As sessÃµes precisam possuir semana/sessÃ£o Ãºnicos e vÃ¡lidos.");
            }
        }

        List<WorkoutPlanExercise> exercises =
                workoutPlanExerciseRepository.findByWorkoutPlanIdOrderByDayNumberAscOrderIndexAsc(plan.getId());
        if (exercises.isEmpty()) errors.add("Adicione pelo menos um exercÃ­cio ao programa.");

        Set<String> sessionIdsWithExercises = new HashSet<>();
        for (WorkoutPlanExercise exercise : exercises) {
            if (exercise.getExercise() == null) errors.add("Existe uma prescriÃ§Ã£o sem exercÃ­cio vinculado.");
            if (exercise.getSets() == null || exercise.getSets() < 1) errors.add("Todo exercÃ­cio precisa ter pelo menos 1 sÃ©rie.");
            if (exercise.getReps() == null && (exercise.getMinReps() == null || exercise.getMaxReps() == null)
                    && exercise.getDurationSeconds() == null) {
                errors.add("Todo exercÃ­cio precisa possuir repetiÃ§Ãµes ou duraÃ§Ã£o.");
            }
            if (exercise.getMinReps() != null && exercise.getMaxReps() != null
                    && exercise.getMinReps() > exercise.getMaxReps()) {
                errors.add("HÃ¡ uma faixa de repetiÃ§Ãµes invÃ¡lida.");
            }
            if (exercise.getTargetRpe() != null
                    && (exercise.getTargetRpe().compareTo(java.math.BigDecimal.ZERO) < 0
                    || exercise.getTargetRpe().compareTo(java.math.BigDecimal.TEN) > 0)) {
                errors.add("HÃ¡ RPE fora da faixa 0â€“10.");
            }
            if (exercise.getTargetRir() != null && exercise.getTargetRir() < 0) {
                errors.add("HÃ¡ RIR negativo na prescriÃ§Ã£o.");
            }
            if (exercise.getStructureNode() == null) {
                warnings.add("Existe exercÃ­cio sem sessÃ£o estrutural vinculada.");
            } else {
                if (!plan.getId().equals(exercise.getStructureNode().getWorkoutPlan().getId())
                        || exercise.getStructureNode().getNodeType() != WorkoutPlanNodeType.SESSION) {
                    errors.add("Existe exercÃ­cio vinculado a uma estrutura invÃ¡lida.");
                } else {
                    sessionIdsWithExercises.add(exercise.getStructureNode().getId());
                }
            }
        }

        for (WorkoutPlanNode session : sessions) {
            if (!sessionIdsWithExercises.contains(session.getId())) {
                errors.add("A sessǜo " + session.getName() + " nǜo possui exerc��cios.");
            }
        }

        if (plan.getDurationWeeks() != null && plan.getDurationWeeks() > 0
                && weeks.stream().map(WorkoutPlanNode::getWeekNumber).filter(java.util.Objects::nonNull).distinct().count()
                < plan.getDurationWeeks()) {
            warnings.add("A quantidade de semanas estruturadas Ã© menor que a duraÃ§Ã£o declarada.");
        }

        return WorkoutPlanPublicationValidationResponse.builder()
                .valid(errors.isEmpty())
                .errors(errors.stream().distinct().toList())
                .warnings(warnings.stream().distinct().toList())
                .build();
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "workoutPlans", allEntries = true),
            @CacheEvict(value = "lists", allEntries = true)
    })
    public MessageResponse activateWorkoutPlan(String workoutPlanId) {
        String userId = SecurityUtils.getCurrentUserId();
        WorkoutPlan plan = findWorkoutPlanById(workoutPlanId);
        validatePlanOwnership(plan);
        if (plan.isActive()) throw new BusinessException(WORKOUT_PLAN_ALREADY_ACTIVATED);
        WorkoutPlanPublicationValidationResponse validation = validateForPublication(workoutPlanId);
        if (!validation.isValid()) throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.VALIDATION_ERROR);
        if (aiProgramGovernanceService.isAIProgramPublication(workoutPlanId)) {
            aiProgramGovernanceService.assertActivationAuthorized(workoutPlanId);
        }
        plan.setLastModifiedBy(userId);
        plan.setActive(true);
        workoutPlanRepository.save(plan);
        return messageMapper.message("Workout Plan Activated");
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "workoutPlans", key = "'byId:' + #workoutPlanId"),
            @CacheEvict(value = "lists", allEntries = true)
    })
    public MessageResponse deactivateWorkoutPlan(String workoutPlanId) {
        String userId = SecurityUtils.getCurrentUserId();
        WorkoutPlan plan = findWorkoutPlanById(workoutPlanId);
        validatePlanOwnership(plan);
        if (!plan.isActive()) throw new BusinessException(WORKOUT_PLAN_ALREADY_DEACTIVATED);
        plan.setLastModifiedBy(userId);
        plan.setActive(false);
        workoutPlanRepository.save(plan);
        return messageMapper.message("Workout Plan Deactivated");
    }

    private TrainerProfile getTrainerProfile() {
        String userId = SecurityUtils.getCurrentUserId();
        return trainerProfileRepository.findTrainerProfileByUserId(userId).orElseThrow(() -> new BusinessException(TRAINER_PROFILE_NOT_FOUND));
    }

    private WorkoutPlan findWorkoutPlanById(String workoutPlanId) {
        return workoutPlanRepository.findById(workoutPlanId)
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_NOT_FOUND));
    }

    private void validateReadAccess(WorkoutPlan plan) {
        if (SecurityUtils.isAdmin()) return;

        if (SecurityUtils.isTrainer()) {
            if (plan.getTrainer() == null
                    || plan.getTrainer().getUser() == null
                    || !plan.getTrainer().getUser().getId().equals(SecurityUtils.getCurrentUserId())) {
                throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
            }
            return;
        }

        if (SecurityUtils.isClient()
                && plan.isActive()
                && !plan.isTemplate()
                && clientWorkoutPlanRepository.existsActiveAssignmentByClientUserIdAndWorkoutPlanId(
                        SecurityUtils.getCurrentUserId(), plan.getId())) {
            return;
        }

        throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
    }

    private void validatePlanOwnership(WorkoutPlan plan) {
        if (SecurityUtils.isAdmin()) return;
        TrainerProfile currentTrainer = getTrainerProfile();
        if (plan.getTrainer() == null || !plan.getTrainer().getId().equals(currentTrainer.getId())) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }
    }

    private String resolveDuplicatedName(String sourceName, String requestedName) {
        String candidate = requestedName == null || requestedName.isBlank() ? sourceName + " (CÃ³pia)" : requestedName.trim();
        return candidate.length() <= 200 ? candidate : candidate.substring(0, 200).trim();
    }
}
