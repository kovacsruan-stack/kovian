package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.workout.dto.request.UpsertWorkoutProgressionRuleRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutProgressionRuleResponse;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutProgressionRule;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanExerciseRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutProgressionRuleRepository;
import com.dev.quikkkk.modules.workout.service.IWorkoutProgressionRuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.dev.quikkkk.core.enums.ErrorCode.VALIDATION_ERROR;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_FORBIDDEN;

@Service
@RequiredArgsConstructor
public class WorkoutProgressionRuleServiceImpl implements IWorkoutProgressionRuleService {
    private final IWorkoutPlanExerciseRepository planExerciseRepository;
    private final IWorkoutProgressionRuleRepository ruleRepository;

    @Override
    @Transactional(readOnly = true)
    public List<WorkoutProgressionRuleResponse> getRules(String workoutPlanExerciseId) {
        ensureAccess(workoutPlanExerciseId);
        return ruleRepository.findByWorkoutPlanExerciseIdOrderByWeekNumberAsc(workoutPlanExerciseId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public WorkoutProgressionRuleResponse upsert(String workoutPlanExerciseId, UpsertWorkoutProgressionRuleRequest request) {
        WorkoutPlanExercise exercise = ensureAccess(workoutPlanExerciseId);
        validateRule(exercise, request);

        WorkoutProgressionRule rule = ruleRepository.findByWorkoutPlanExerciseIdAndWeekNumberForUpdate(workoutPlanExerciseId, request.getWeekNumber())
                .orElseGet(WorkoutProgressionRule::new);
        rule.setWorkoutPlanExercise(exercise);
        rule.setWeekNumber(request.getWeekNumber());
        rule.setTargetLoadKg(request.getTargetLoadKg());
        rule.setMinReps(request.getMinReps());
        rule.setMaxReps(request.getMaxReps());
        rule.setTargetRpe(request.getTargetRpe());
        rule.setTargetRir(request.getTargetRir());
        rule.setProgressionValue(request.getProgressionValue());
        rule.setProgressionStrategy(request.getProgressionStrategy());
        rule.setNotes(request.getNotes());
        rule.setLastModifiedBy(SecurityUtils.getCurrentUserId());
        return toResponse(ruleRepository.save(rule));
    }

    @Override
    @Transactional
    public void delete(String workoutPlanExerciseId, Integer weekNumber) {
        WorkoutPlanExercise exercise = ensureAccess(workoutPlanExerciseId);
        int duration = exercise.getWorkoutPlan().getDurationWeeks() == null ? 1 : Math.max(1, exercise.getWorkoutPlan().getDurationWeeks());
        if (weekNumber == null || weekNumber < 1 || weekNumber > duration) throw new BusinessException(VALIDATION_ERROR);
        ruleRepository.deleteByWorkoutPlanExerciseIdAndWeekNumber(workoutPlanExerciseId, weekNumber);
    }

    private void validateRule(WorkoutPlanExercise exercise, UpsertWorkoutProgressionRuleRequest request) {
        int duration = exercise.getWorkoutPlan().getDurationWeeks() == null ? 1 : Math.max(1, exercise.getWorkoutPlan().getDurationWeeks());
        if (request.getWeekNumber() == null || request.getWeekNumber() < 1 || request.getWeekNumber() > duration) {
            throw new BusinessException(VALIDATION_ERROR);
        }
        if (request.getMinReps() != null && request.getMaxReps() != null && request.getMinReps() > request.getMaxReps()) {
            throw new BusinessException(VALIDATION_ERROR);
        }
    }

    private WorkoutPlanExercise ensureAccess(String exerciseId) {
        WorkoutPlanExercise exercise = planExerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_FORBIDDEN));
        if (!SecurityUtils.isAdmin() && !exercise.getWorkoutPlan().getTrainer().getUser().getId().equals(SecurityUtils.getCurrentUserId())) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }
        return exercise;
    }

    private WorkoutProgressionRuleResponse toResponse(WorkoutProgressionRule rule) {
        return WorkoutProgressionRuleResponse.builder()
                .id(rule.getId())
                .workoutPlanExerciseId(rule.getWorkoutPlanExercise().getId())
                .weekNumber(rule.getWeekNumber())
                .targetLoadKg(rule.getTargetLoadKg())
                .minReps(rule.getMinReps())
                .maxReps(rule.getMaxReps())
                .targetRpe(rule.getTargetRpe())
                .targetRir(rule.getTargetRir())
                .progressionValue(rule.getProgressionValue())
                .progressionStrategy(rule.getProgressionStrategy())
                .notes(rule.getNotes())
                .build();
    }
}
