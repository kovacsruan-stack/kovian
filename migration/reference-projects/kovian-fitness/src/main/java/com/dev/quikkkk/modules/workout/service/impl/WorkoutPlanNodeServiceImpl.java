package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.mapper.MessageMapper;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.workout.dto.request.CreateWorkoutPlanNodeRequest;
import com.dev.quikkkk.modules.workout.dto.request.ReorderWorkoutPlanNodeRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanNodeResponse;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanNode;
import com.dev.quikkkk.modules.workout.entity.WorkoutProgressionRule;
import com.dev.quikkkk.modules.workout.enums.WorkoutPlanNodeType;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanExerciseRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanNodeRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutProgressionRuleRepository;
import com.dev.quikkkk.modules.workout.service.IWorkoutPlanNodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.dev.quikkkk.core.enums.ErrorCode.DUPLICATE_RESOURCE;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_FORBIDDEN;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class WorkoutPlanNodeServiceImpl implements IWorkoutPlanNodeService {
    private final IWorkoutPlanRepository workoutPlanRepository;
    private final IWorkoutPlanNodeRepository nodeRepository;
    private final IWorkoutPlanExerciseRepository exerciseRepository;
    private final IWorkoutProgressionRuleRepository progressionRuleRepository;
    private final MessageMapper messageMapper;

    @Override
    @Transactional
    public WorkoutPlanNodeResponse createNode(String planId, CreateWorkoutPlanNodeRequest request) {
        WorkoutPlan plan = findOwnedPlan(planId);
        WorkoutPlanNode parent = resolveParent(plan, request.getParentId());
        validateHierarchy(request.getNodeType(), parent);
        validateNodeNumbers(request);
        ensureOrderAvailable(planId, request.getParentId(), request.getOrderIndex(), null);

        WorkoutPlanNode node = new WorkoutPlanNode();
        node.setWorkoutPlan(plan);
        node.setParent(parent);
        node.setNodeType(request.getNodeType());
        node.setName(request.getName().trim());
        node.setDescription(request.getDescription());
        node.setOrderIndex(request.getOrderIndex());
        node.setWeekNumber(request.getWeekNumber());
        node.setSessionNumber(request.getSessionNumber());
        node.setCreatedBy(SecurityUtils.getCurrentUserId());
        WorkoutPlanNode saved = nodeRepository.save(node);
        normalizeProgramNumbers(planId);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkoutPlanNodeResponse> getTree(String planId) {
        findOwnedPlan(planId);
        return nodeRepository.findByWorkoutPlanIdOrderByOrderIndexAsc(planId).stream()
                .filter(node -> node.getParent() == null)
                .map(this::toTreeResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WorkoutPlanNodeResponse getNode(String planId, String nodeId) {
        findOwnedPlan(planId);
        return toResponse(findNode(planId, nodeId));
    }

    @Override
    @Transactional
    public WorkoutPlanNodeResponse updateNode(String planId, String nodeId, CreateWorkoutPlanNodeRequest request) {
        findOwnedPlan(planId);
        WorkoutPlanNode node = findNode(planId, nodeId);
        WorkoutPlanNode parent = resolveParent(planId, request.getParentId(), nodeId);
        validateHierarchy(request.getNodeType(), parent);
        validateNodeNumbers(request);
        validateNoCycle(node, parent);
        ensureOrderAvailable(planId, request.getParentId(), request.getOrderIndex(), nodeId);
        if (!node.getChildren().isEmpty() && node.getNodeType() != request.getNodeType()) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }

        node.setParent(parent);
        node.setNodeType(request.getNodeType());
        node.setName(request.getName().trim());
        node.setDescription(request.getDescription());
        node.setOrderIndex(request.getOrderIndex());
        node.setWeekNumber(request.getWeekNumber());
        node.setSessionNumber(request.getSessionNumber());
        node.setLastModifiedBy(SecurityUtils.getCurrentUserId());
        WorkoutPlanNode saved = nodeRepository.save(node);
        normalizeProgramNumbers(planId);
        return toResponse(saved);
    }

    @Override
    @Transactional
    public WorkoutPlanNodeResponse duplicateNode(String planId, String nodeId, String name) {
        WorkoutPlan plan = findOwnedPlan(planId);
        WorkoutPlanNode source = findNode(planId, nodeId);
        List<WorkoutPlanNode> subtree = collectSubtree(source);
        WorkoutPlanNode sourceParent = source.getParent();
        int newOrder = nextSiblingOrder(planId, sourceParent == null ? null : sourceParent.getId());

        Map<String, WorkoutPlanNode> copies = new LinkedHashMap<>();
        for (WorkoutPlanNode original : subtree) {
            WorkoutPlanNode copy = new WorkoutPlanNode();
            copy.setWorkoutPlan(plan);
            copy.setNodeType(original.getNodeType());
            copy.setName(original == source ? resolveCopyName(original.getName(), name) : original.getName());
            copy.setDescription(original.getDescription());
            copy.setOrderIndex(original == source ? newOrder : original.getOrderIndex());
            copy.setWeekNumber(original.getWeekNumber());
            copy.setSessionNumber(original.getSessionNumber());
            copy.setCreatedBy(SecurityUtils.getCurrentUserId());
            copies.put(original.getId(), copy);
        }

        for (WorkoutPlanNode original : subtree) {
            WorkoutPlanNode copy = copies.get(original.getId());
            if (original == source) {
                copy.setParent(sourceParent);
                continue;
            }
            WorkoutPlanNode copiedParent = copies.get(original.getParent().getId());
            if (copiedParent == null) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
            copy.setParent(copiedParent);
        }
        nodeRepository.saveAll(copies.values());

        List<WorkoutPlanExercise> sourceExercises = exerciseRepository
                .findByWorkoutPlanIdOrderByDayNumberAscOrderIndexAsc(planId);
        Map<String, WorkoutPlanExercise> exerciseCopies = new HashMap<>();
        for (WorkoutPlanExercise original : sourceExercises) {
            WorkoutPlanNode structureNode = original.getStructureNode();
            if (structureNode == null || !copies.containsKey(structureNode.getId())) continue;

            WorkoutPlanExercise copy = copyExercise(original, plan, copies.get(structureNode.getId()));
            exerciseRepository.save(copy);
            exerciseCopies.put(original.getId(), copy);
        }

        for (Map.Entry<String, WorkoutPlanExercise> entry : exerciseCopies.entrySet()) {
            List<WorkoutProgressionRule> rules = progressionRuleRepository
                    .findByWorkoutPlanExerciseIdOrderByWeekNumberAsc(entry.getKey());
            for (WorkoutProgressionRule original : rules) {
                WorkoutProgressionRule copy = new WorkoutProgressionRule();
                copy.setWorkoutPlanExercise(entry.getValue());
                copy.setWeekNumber(original.getWeekNumber());
                copy.setTargetLoadKg(original.getTargetLoadKg());
                copy.setMinReps(original.getMinReps());
                copy.setMaxReps(original.getMaxReps());
                copy.setTargetRpe(original.getTargetRpe());
                copy.setTargetRir(original.getTargetRir());
                copy.setProgressionValue(original.getProgressionValue());
                copy.setProgressionStrategy(original.getProgressionStrategy());
                copy.setNotes(original.getNotes());
                copy.setCreatedBy(SecurityUtils.getCurrentUserId());
                progressionRuleRepository.save(copy);
            }
        }

        normalizeProgramNumbers(planId);
        return toResponse(copies.get(source.getId()));
    }

    @Override
    @Transactional
    public MessageResponse reorderNodes(String planId, String parentId, ReorderWorkoutPlanNodeRequest request) {
        findOwnedPlan(planId);
        List<WorkoutPlanNode> siblings = parentId == null || parentId.isBlank()
                ? nodeRepository.findByWorkoutPlanIdOrderByOrderIndexAsc(planId).stream()
                    .filter(node -> node.getParent() == null)
                    .sorted(Comparator.comparing(WorkoutPlanNode::getOrderIndex))
                    .toList()
                : nodeRepository.findByParentIdOrderByOrderIndexAsc(parentId);

        validateReorderSet(siblings, request.getNodeIds());
        Map<String, WorkoutPlanNode> byId = siblings.stream()
                .collect(Collectors.toMap(WorkoutPlanNode::getId, node -> node));

        for (int index = 0; index < request.getNodeIds().size(); index++) {
            WorkoutPlanNode node = byId.get(request.getNodeIds().get(index));
            node.setOrderIndex(index);
            node.setLastModifiedBy(SecurityUtils.getCurrentUserId());
        }
        nodeRepository.saveAll(siblings);
        normalizeProgramNumbers(planId);
        return messageMapper.message("Workout Plan Structure Reordered");
    }

    @Override
    @Transactional
    public void deleteNode(String planId, String nodeId) {
        findOwnedPlan(planId);
        WorkoutPlanNode node = findNode(planId, nodeId);
        if (!node.getChildren().isEmpty()) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        if (exerciseRepository.existsByStructureNodeId(nodeId)) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }
        nodeRepository.delete(node);
    }

    private WorkoutPlanExercise copyExercise(WorkoutPlanExercise original, WorkoutPlan plan, WorkoutPlanNode structureNode) {
        Exercise exercise = original.getExercise();
        return WorkoutPlanExercise.builder()
                .workoutPlan(plan)
                .exercise(exercise)
                .structureNode(structureNode)
                .dayNumber(original.getDayNumber())
                .orderIndex(original.getOrderIndex())
                .sets(original.getSets())
                .reps(original.getReps())
                .minReps(original.getMinReps())
                .maxReps(original.getMaxReps())
                .durationSeconds(original.getDurationSeconds())
                .restSeconds(original.getRestSeconds())
                .targetLoadKg(original.getTargetLoadKg())
                .targetRpe(original.getTargetRpe())
                .targetRir(original.getTargetRir())
                .progressionValue(original.getProgressionValue())
                .progressionStrategy(original.getProgressionStrategy())
                .tempo(original.getTempo())
                .technique(original.getTechnique())
                .notes(original.getNotes())
                .createdBy(SecurityUtils.getCurrentUserId())
                .build();
    }

    private List<WorkoutPlanNode> collectSubtree(WorkoutPlanNode root) {
        List<WorkoutPlanNode> result = new ArrayList<>();
        collectSubtree(root, result);
        return result;
    }

    private void collectSubtree(WorkoutPlanNode node, List<WorkoutPlanNode> result) {
        result.add(node);
        node.getChildren().stream()
                .sorted(Comparator.comparing(WorkoutPlanNode::getOrderIndex))
                .forEach(child -> collectSubtree(child, result));
    }

    private int nextSiblingOrder(String planId, String parentId) {
        List<WorkoutPlanNode> siblings = parentId == null
                ? nodeRepository.findByWorkoutPlanIdOrderByOrderIndexAsc(planId).stream()
                    .filter(node -> node.getParent() == null).toList()
                : nodeRepository.findByParentIdOrderByOrderIndexAsc(parentId);
        return siblings.stream().map(WorkoutPlanNode::getOrderIndex).filter(java.util.Objects::nonNull)
                .max(Integer::compareTo).map(value -> value + 1).orElse(0);
    }

    private void normalizeProgramNumbers(String planId) {
        List<WorkoutPlanNode> mesocycles = nodeRepository.findByWorkoutPlanIdOrderByOrderIndexAsc(planId).stream()
                .filter(node -> node.getParent() == null && node.getNodeType() == WorkoutPlanNodeType.MESOCYCLE)
                .sorted(Comparator.comparing(WorkoutPlanNode::getOrderIndex)).toList();
        List<WorkoutPlanExercise> exercises = exerciseRepository
                .findByWorkoutPlanIdOrderByDayNumberAscOrderIndexAsc(planId);
        List<WorkoutPlanExercise> synchronizedExercises = new ArrayList<>();

        int weekNumber = 1;
        for (WorkoutPlanNode mesocycle : mesocycles) {
            List<WorkoutPlanNode> weeks = mesocycle.getChildren().stream()
                    .filter(node -> node.getNodeType() == WorkoutPlanNodeType.WEEK)
                    .sorted(Comparator.comparing(WorkoutPlanNode::getOrderIndex)).toList();
            for (WorkoutPlanNode week : weeks) {
                week.setWeekNumber(weekNumber);
                week.setLastModifiedBy(SecurityUtils.getCurrentUserId());
                int sessionNumber = 1;
                for (WorkoutPlanNode session : week.getChildren().stream()
                        .filter(node -> node.getNodeType() == WorkoutPlanNodeType.SESSION)
                        .sorted(Comparator.comparing(WorkoutPlanNode::getOrderIndex)).toList()) {
                    session.setWeekNumber(weekNumber);
                    session.setSessionNumber(sessionNumber);
                    session.setLastModifiedBy(SecurityUtils.getCurrentUserId());

                    int normalizedSessionNumber = sessionNumber;
                    exercises.stream()
                            .filter(exercise -> exercise.getStructureNode() != null
                                    && session.getId().equals(exercise.getStructureNode().getId()))
                            .forEach(exercise -> {
                                if (!Integer.valueOf(normalizedSessionNumber).equals(exercise.getDayNumber())) {
                                    exercise.setDayNumber(normalizedSessionNumber);
                                    synchronizedExercises.add(exercise);
                                }
                            });
                    sessionNumber++;
                }
                weekNumber++;
            }
        }
        if (!synchronizedExercises.isEmpty()) {
            exerciseRepository.saveAll(synchronizedExercises);
        }
    }

    private void validateReorderSet(List<WorkoutPlanNode> siblings, List<String> requestedIds) {
        if (siblings.size() != requestedIds.size()) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        Set<String> actual = siblings.stream().map(WorkoutPlanNode::getId).collect(Collectors.toSet());
        Set<String> requested = new HashSet<>(requestedIds);
        if (actual.size() != requested.size() || !actual.equals(requested)) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
    }

    private void ensureOrderAvailable(String planId, String parentId, Integer orderIndex, String currentId) {
        boolean exists = currentId == null
                ? nodeRepository.existsByWorkoutPlanIdAndParentIdAndOrderIndex(planId, parentId, orderIndex)
                : nodeRepository.existsByWorkoutPlanIdAndParentIdAndOrderIndexAndIdNot(planId, parentId, orderIndex, currentId);
        if (exists) throw new BusinessException(DUPLICATE_RESOURCE);
    }

    private WorkoutPlan findOwnedPlan(String planId) {
        WorkoutPlan plan = workoutPlanRepository.findById(planId)
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_NOT_FOUND));
        if (!SecurityUtils.isAdmin() && !plan.getTrainer().getUser().getId().equals(SecurityUtils.getCurrentUserId())) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }
        return plan;
    }

    private WorkoutPlanNode resolveParent(WorkoutPlan plan, String parentId) {
        if (parentId == null || parentId.isBlank()) return null;
        return nodeRepository.findById(parentId)
                .filter(node -> node.getWorkoutPlan().getId().equals(plan.getId()))
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_FORBIDDEN));
    }

    private WorkoutPlanNode resolveParent(String planId, String parentId, String currentNodeId) {
        if (parentId == null || parentId.isBlank()) return null;
        if (parentId.equals(currentNodeId)) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        return nodeRepository.findById(parentId)
                .filter(node -> node.getWorkoutPlan().getId().equals(planId))
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_FORBIDDEN));
    }

    private void validateHierarchy(WorkoutPlanNodeType type, WorkoutPlanNode parent) {
        if (type == WorkoutPlanNodeType.MESOCYCLE && parent != null) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        if (type == WorkoutPlanNodeType.WEEK && (parent == null || parent.getNodeType() != WorkoutPlanNodeType.MESOCYCLE)) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        if (type == WorkoutPlanNodeType.SESSION && (parent == null || parent.getNodeType() != WorkoutPlanNodeType.WEEK)) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
    }

    private void validateNodeNumbers(CreateWorkoutPlanNodeRequest request) {
        if (request.getNodeType() == WorkoutPlanNodeType.WEEK && request.getWeekNumber() == null) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        if (request.getNodeType() == WorkoutPlanNodeType.SESSION && (request.getWeekNumber() == null || request.getSessionNumber() == null)) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        if (request.getNodeType() == WorkoutPlanNodeType.MESOCYCLE && (request.getWeekNumber() != null || request.getSessionNumber() != null)) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
    }

    private void validateNoCycle(WorkoutPlanNode node, WorkoutPlanNode proposedParent) {
        Set<String> visited = new HashSet<>();
        WorkoutPlanNode cursor = proposedParent;
        while (cursor != null) {
            if (!visited.add(cursor.getId()) || cursor.getId().equals(node.getId())) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
            cursor = cursor.getParent();
        }
    }

    private WorkoutPlanNode findNode(String planId, String nodeId) {
        return nodeRepository.findById(nodeId)
                .filter(node -> node.getWorkoutPlan().getId().equals(planId))
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_NOT_FOUND));
    }

    private String resolveCopyName(String sourceName, String requestedName) {
        String candidate = requestedName == null || requestedName.isBlank() ? sourceName + " (Cópia)" : requestedName.trim();
        return candidate.length() <= 160 ? candidate : candidate.substring(0, 160).trim();
    }

    private WorkoutPlanNodeResponse toTreeResponse(WorkoutPlanNode node) {
        return toResponse(node, node.getChildren().stream()
                .sorted(Comparator.comparing(WorkoutPlanNode::getOrderIndex))
                .map(this::toTreeResponse).toList());
    }

    private WorkoutPlanNodeResponse toResponse(WorkoutPlanNode node) { return toResponse(node, List.of()); }

    private WorkoutPlanNodeResponse toResponse(WorkoutPlanNode node, List<WorkoutPlanNodeResponse> children) {
        return WorkoutPlanNodeResponse.builder()
                .id(node.getId())
                .workoutPlanId(node.getWorkoutPlan().getId())
                .parentId(node.getParent() == null ? null : node.getParent().getId())
                .nodeType(node.getNodeType())
                .name(node.getName())
                .description(node.getDescription())
                .orderIndex(node.getOrderIndex())
                .weekNumber(node.getWeekNumber())
                .sessionNumber(node.getSessionNumber())
                .children(children)
                .build();
    }
}
