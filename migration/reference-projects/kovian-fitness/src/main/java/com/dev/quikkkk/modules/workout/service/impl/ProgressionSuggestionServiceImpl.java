package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.workout.dto.request.ProgressionAnalysisRequest;
import com.dev.quikkkk.modules.workout.dto.request.ProgressionSuggestionReviewRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdatePlanExerciseRequest;
import com.dev.quikkkk.modules.workout.dto.response.ProgressionAnalysisResponse;
import com.dev.quikkkk.modules.workout.dto.response.ProgressionSuggestionResponse;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.ProgressionSuggestion;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import com.dev.quikkkk.modules.workout.enums.ProgressionSuggestionStatus;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IProgressionSuggestionRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanExerciseRepository;
import com.dev.quikkkk.modules.workout.service.IProgressionAnalysisService;
import com.dev.quikkkk.modules.workout.service.IProgressionSuggestionService;
import com.dev.quikkkk.modules.workout.service.IWorkoutPlanExerciseService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_FORBIDDEN;

@Service
@RequiredArgsConstructor
public class ProgressionSuggestionServiceImpl implements IProgressionSuggestionService {
    private final IProgressionAnalysisService analysisService;
    private final IProgressionSuggestionRepository suggestionRepository;
    private final IWorkoutPlanExerciseRepository planExerciseRepository;
    private final IClientWorkoutPlanRepository assignmentRepository;
    private final IWorkoutPlanExerciseService planExerciseService;

    @Override
    @Transactional
    public ProgressionSuggestionResponse analyzeAndCreate(ProgressionAnalysisRequest request) {
        ProgressionAnalysisResponse analysis = analysisService.analyze(request);
        if (!analysis.isEligible()) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }

        ClientWorkoutPlan assignment = assignmentRepository.findByIdForUpdate(request.getAssignmentId())
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_FORBIDDEN));
        WorkoutPlanExercise exercise = planExerciseRepository.findById(request.getWorkoutPlanExerciseId())
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_FORBIDDEN));
        validateAccess(exercise, assignment);

        List<ProgressionSuggestion> pending = suggestionRepository
                .findByWorkoutPlanExerciseIdAndAssignmentIdAndStatus(
                        request.getWorkoutPlanExerciseId(), request.getAssignmentId(), ProgressionSuggestionStatus.PENDING);
        if (!pending.isEmpty()) return toResponse(pending.get(0));

        ProgressionSuggestion suggestion = new ProgressionSuggestion();
        suggestion.setWorkoutPlanExercise(exercise);
        suggestion.setAssignment(assignment);
        suggestion.setStrategy(analysis.getStrategy());
        suggestion.setStatus(ProgressionSuggestionStatus.PENDING);
        suggestion.setSuggestedLoadKg(analysis.getSuggestedLoadKg());
        suggestion.setSuggestedReps(analysis.getSuggestedReps());
        suggestion.setAction(analysis.getAction());
        suggestion.setReason(analysis.getReason());
        return toResponse(suggestionRepository.save(suggestion));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProgressionSuggestionResponse> listByAssignment(String assignmentId) {
        ClientWorkoutPlan assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_FORBIDDEN));
        if (!SecurityUtils.isAdmin()
                && !assignment.getWorkoutPlan().getTrainer().getUser().getId().equals(SecurityUtils.getCurrentUserId())) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }
        return suggestionRepository.findByAssignmentIdOrderByCreatedDateDesc(assignmentId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public ProgressionSuggestionResponse review(String suggestionId, ProgressionSuggestionReviewRequest request) {
        ProgressionSuggestion suggestion = findOwnedSuggestion(suggestionId);
        if (suggestion.getStatus() != ProgressionSuggestionStatus.PENDING) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }
        suggestion.setReviewerUserId(SecurityUtils.getCurrentUserId());
        suggestion.setReviewedAt(LocalDateTime.now());
        suggestion.setReviewNote(request.getNote());
        suggestion.setStatus(request.isApprove()
                ? ProgressionSuggestionStatus.APPROVED
                : ProgressionSuggestionStatus.REJECTED);
        return toResponse(suggestionRepository.save(suggestion));
    }

    @Override
    @Transactional
    public ProgressionSuggestionResponse apply(String suggestionId) {
        ProgressionSuggestion suggestion = findOwnedSuggestion(suggestionId);
        if (suggestion.getStatus() != ProgressionSuggestionStatus.APPROVED) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }

        WorkoutPlanExercise current = suggestion.getWorkoutPlanExercise();
        UpdatePlanExerciseRequest request = UpdatePlanExerciseRequest.builder()
                .sets(current.getSets())
                .reps(suggestion.getSuggestedReps() != null ? suggestion.getSuggestedReps() : current.getReps())
                .minReps(current.getMinReps())
                .maxReps(current.getMaxReps())
                .durationSeconds(current.getDurationSeconds())
                .restSeconds(current.getRestSeconds())
                .targetLoadKg(suggestion.getSuggestedLoadKg() != null ? suggestion.getSuggestedLoadKg() : current.getTargetLoadKg())
                .targetRpe(current.getTargetRpe())
                .targetRir(current.getTargetRir())
                .progressionValue(current.getProgressionValue())
                .progressionStrategy(current.getProgressionStrategy())
                .tempo(current.getTempo())
                .technique(current.getTechnique())
                .notes(current.getNotes())
                .build();

        planExerciseService.updatePlanExercise(current.getWorkoutPlan().getId(), current.getId(), request);
        suggestion.setStatus(ProgressionSuggestionStatus.APPLIED);
        suggestion.setAppliedAt(LocalDateTime.now());
        return toResponse(suggestionRepository.save(suggestion));
    }

    private ProgressionSuggestion findOwnedSuggestion(String suggestionId) {
        ProgressionSuggestion suggestion = suggestionRepository.findByIdForUpdate(suggestionId)
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_FORBIDDEN));
        validateAccess(suggestion.getWorkoutPlanExercise(), suggestion.getAssignment());
        return suggestion;
    }

    private void validateAccess(WorkoutPlanExercise exercise, ClientWorkoutPlan assignment) {
        if (!exercise.getWorkoutPlan().getId().equals(assignment.getWorkoutPlan().getId())) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }
        if (!SecurityUtils.isAdmin()
                && !exercise.getWorkoutPlan().getTrainer().getUser().getId().equals(SecurityUtils.getCurrentUserId())) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }
    }

    private ProgressionSuggestionResponse toResponse(ProgressionSuggestion s) {
        return ProgressionSuggestionResponse.builder()
                .id(s.getId())
                .workoutPlanExerciseId(s.getWorkoutPlanExercise().getId())
                .assignmentId(s.getAssignment().getId())
                .strategy(s.getStrategy())
                .status(s.getStatus())
                .suggestedLoadKg(s.getSuggestedLoadKg())
                .suggestedReps(s.getSuggestedReps())
                .action(s.getAction())
                .reason(s.getReason())
                .reviewerUserId(s.getReviewerUserId())
                .reviewedAt(s.getReviewedAt())
                .appliedAt(s.getAppliedAt())
                .reviewNote(s.getReviewNote())
                .build();
    }
}
