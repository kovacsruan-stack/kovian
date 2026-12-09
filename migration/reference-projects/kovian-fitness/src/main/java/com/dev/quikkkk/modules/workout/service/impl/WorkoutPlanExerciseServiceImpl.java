package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.modules.workout.dto.request.AddExerciseToPlanRequest;
import com.dev.quikkkk.modules.workout.dto.request.ReorderWorkoutPlanExerciseItem;
import com.dev.quikkkk.modules.workout.dto.request.ReorderWorkoutPlanExerciseRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdatePlanExerciseRequest;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanExerciseResponse;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanNode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.mapper.MessageMapper;
import com.dev.quikkkk.modules.workout.mapper.WorkoutPlanExerciseMapper;
import com.dev.quikkkk.modules.workout.repository.IExerciseRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanExerciseRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanNodeRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.service.IWorkoutPlanExerciseService;
import com.dev.quikkkk.core.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static com.dev.quikkkk.core.enums.ErrorCode.DUPLICATE_EXERCISE_ORDER;
import static com.dev.quikkkk.core.enums.ErrorCode.DUPLICATE_RESOURCE;
import static com.dev.quikkkk.core.enums.ErrorCode.EXERCISE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.INVALID_WORKOUT_DAY;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_FORBIDDEN;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class WorkoutPlanExerciseServiceImpl implements IWorkoutPlanExerciseService {
    private final IWorkoutPlanExerciseRepository workoutPlanExerciseRepository;
    private final IWorkoutPlanRepository workoutPlanRepository;
    private final IWorkoutPlanNodeRepository workoutPlanNodeRepository;
    private final IExerciseRepository exerciseRepository;
    private final WorkoutPlanExerciseMapper workoutPlanExerciseMapper;
    private final MessageMapper messageMapper;

    @Override
    @Transactional
    public WorkoutPlanExerciseResponse addExerciseToPlan(String workoutPlanId, AddExerciseToPlanRequest request) {
        WorkoutPlan plan = findOwnedPlan(workoutPlanId);
        Exercise exercise = exerciseRepository.findById(request.getExerciseId())
                .orElseThrow(() -> new BusinessException(EXERCISE_NOT_FOUND));
        if (!exercise.isActive()) {
            throw new BusinessException(com.dev.quikkkk.core.enums.ErrorCode.EXERCISE_DEACTIVATED);
        }
        WorkoutPlanNode structureNode = resolveSessionNode(plan, request.getStructureNodeId());
        boolean alreadyExists = plan.getExercises().stream().anyMatch(existing -> {
            if (!existing.getExercise().getId().equals(request.getExerciseId())) return false;
            if (structureNode != null) return structureNode.getId().equals(existing.getStructureNode() == null ? null : existing.getStructureNode().getId());
            return existing.getStructureNode() == null && existing.getDayNumber().equals(request.getDayNumber());
        });
        if (alreadyExists) throw new BusinessException(DUPLICATE_RESOURCE);
        WorkoutPlanExercise workoutPlanExercise = workoutPlanExerciseMapper.toEntity(request, exercise, plan);
        workoutPlanExercise.setStructureNode(structureNode);
        plan.getExercises().add(workoutPlanExercise);
        workoutPlanExerciseRepository.save(workoutPlanExercise);
        return workoutPlanExerciseMapper.toResponse(workoutPlanExercise);
    }

    @Override
    @Transactional
    public WorkoutPlanExerciseResponse updatePlanExercise(String workoutPlanId, String exerciseId, UpdatePlanExerciseRequest request) {
        findOwnedPlan(workoutPlanId);
        WorkoutPlanExercise wpe = findPlanExercise(exerciseId);
        if (!wpe.getWorkoutPlan().getId().equals(workoutPlanId)) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        workoutPlanExerciseMapper.update(request, wpe, SecurityUtils.getCurrentUserId());
        return workoutPlanExerciseMapper.toResponse(wpe);
    }

    @Override
    @Transactional
    public MessageResponse deletePlanExercise(String workoutPlanId, String exerciseId, Integer dayNumber, String structureNodeId) {
        WorkoutPlan plan = findOwnedPlan(workoutPlanId);
        WorkoutPlanExercise wpe = findPlanExercise(exerciseId);
        if (!wpe.getWorkoutPlan().getId().equals(workoutPlanId)) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);

        WorkoutPlanNode structureNode = resolveSessionNode(plan, structureNodeId);
        if (structureNode != null) {
            if (wpe.getStructureNode() == null || !structureNode.getId().equals(wpe.getStructureNode().getId())) {
                throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
            }
        } else if (dayNumber != null && !wpe.getDayNumber().equals(dayNumber)) {
            throw new BusinessException(INVALID_WORKOUT_DAY);
        }

        workoutPlanExerciseRepository.delete(wpe);
        return messageMapper.message("Exercise removed from plan");
    }

    @Override
    @Transactional
    public MessageResponse reorderExercises(String workoutPlanId, ReorderWorkoutPlanExerciseRequest request) {
        WorkoutPlan plan = findOwnedPlan(workoutPlanId);
        WorkoutPlanNode structureNode = resolveSessionNode(plan, request.getStructureNodeId());

        List<WorkoutPlanExercise> scopedExercises = plan.getExercises().stream()
                .filter(exercise -> sameScope(exercise, request.getDay(), structureNode))
                .toList();
        if (scopedExercises.isEmpty()) throw new BusinessException(INVALID_WORKOUT_DAY);

        Map<String, WorkoutPlanExercise> exercisesById = scopedExercises.stream()
                .collect(Collectors.toMap(WorkoutPlanExercise::getId, exercise -> exercise));
        for (ReorderWorkoutPlanExerciseItem item : request.getExercises()) {
            if (!exercisesById.containsKey(item.getPlanExerciseId())) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }

        Set<Integer> orderIndexes = request.getExercises().stream()
                .map(ReorderWorkoutPlanExerciseItem::getOrderIndex)
                .collect(Collectors.toSet());
        if (orderIndexes.size() != request.getExercises().size()
                || request.getExercises().size() != scopedExercises.size()) {
            throw new BusinessException(DUPLICATE_EXERCISE_ORDER);
        }

        for (ReorderWorkoutPlanExerciseItem item : request.getExercises()) {
            exercisesById.get(item.getPlanExerciseId()).setOrderIndex(item.getOrderIndex());
        }
        normalizeOrderIndexes(scopedExercises);
        return messageMapper.message("Exercise reordered successfully");
    }

    private boolean sameScope(WorkoutPlanExercise exercise, Integer day, WorkoutPlanNode structureNode) {
        if (structureNode != null) {
            return exercise.getStructureNode() != null
                    && structureNode.getId().equals(exercise.getStructureNode().getId());
        }
        return exercise.getStructureNode() == null && day != null && day.equals(exercise.getDayNumber());
    }

    private WorkoutPlanNode resolveSessionNode(WorkoutPlan plan, String nodeId) {
        if (nodeId == null || nodeId.isBlank()) return null;
        WorkoutPlanNode node = workoutPlanNodeRepository.findById(nodeId)
                .filter(candidate -> candidate.getWorkoutPlan().getId().equals(plan.getId()))
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_FORBIDDEN));
        if (node.getNodeType() != com.dev.quikkkk.modules.workout.enums.WorkoutPlanNodeType.SESSION) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }
        return node;
    }

    private WorkoutPlan findOwnedPlan(String workoutPlanId) {
        WorkoutPlan plan = workoutPlanRepository.findById(workoutPlanId).orElseThrow(() -> new BusinessException(WORKOUT_PLAN_NOT_FOUND));
        if (!SecurityUtils.isAdmin() && !plan.getTrainer().getUser().getId().equals(SecurityUtils.getCurrentUserId())) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        return plan;
    }

    private WorkoutPlanExercise findPlanExercise(String exerciseId) {
        return workoutPlanExerciseRepository.findById(exerciseId).orElseThrow(() -> new BusinessException(EXERCISE_NOT_FOUND));
    }

    private void normalizeOrderIndexes(List<WorkoutPlanExercise> exercises) {
        exercises.stream()
                .sorted(Comparator.comparing(WorkoutPlanExercise::getOrderIndex))
                .forEachOrdered(new Consumer<>() {
                    private int index;
                    @Override
                    public void accept(WorkoutPlanExercise exercise) {
                        exercise.setOrderIndex(index++);
                    }
                });
    }
}
