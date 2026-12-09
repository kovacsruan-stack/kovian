package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.PaginationUtils;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.user.repository.ITrainerProfileRepository;
import com.dev.quikkkk.modules.workout.dto.request.WorkoutTemplateNameRequest;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanResponse;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.mapper.WorkoutPlanMapper;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.service.IWorkoutPlanService;
import com.dev.quikkkk.modules.workout.service.IWorkoutTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.dev.quikkkk.core.enums.ErrorCode.TRAINER_PROFILE_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_FORBIDDEN;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_PLAN_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class WorkoutTemplateServiceImpl implements IWorkoutTemplateService {
    private final IWorkoutPlanRepository workoutPlanRepository;
    private final ITrainerProfileRepository trainerProfileRepository;
    private final IWorkoutPlanService workoutPlanService;
    private final WorkoutPlanMapper workoutPlanMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<WorkoutPlanResponse> getMyTemplates(int page, int size) {
        Pageable pageable = PaginationUtils.createPageRequest(page, size, "createdDate");
        Page<WorkoutPlan> templates = workoutPlanRepository.findByTrainerIdAndTemplateTrue(
                getCurrentTrainerId(), pageable);
        return PaginationUtils.toPageResponse(templates, workoutPlanMapper::toResponse);
    }

    @Override
    @Transactional
    public WorkoutPlanResponse saveAsTemplate(String workoutPlanId, WorkoutTemplateNameRequest request) {
        WorkoutPlan source = findOwnedPlan(workoutPlanId);
        if (source.isTemplate()) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);

        WorkoutPlanResponse copyResponse = workoutPlanService.duplicateWorkoutPlan(workoutPlanId, request.name().trim());
        WorkoutPlan copy = findOwnedPlan(copyResponse.getId());
        copy.setTemplate(true);
        copy.setActive(false);
        copy.setLastModifiedBy(SecurityUtils.getCurrentUserId());
        workoutPlanRepository.save(copy);
        return workoutPlanMapper.toResponse(copy);
    }

    @Override
    @Transactional
    public WorkoutPlanResponse instantiateTemplate(String templateId, WorkoutTemplateNameRequest request) {
        WorkoutPlan template = findOwnedPlan(templateId);
        if (!template.isTemplate()) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        return workoutPlanService.duplicateWorkoutPlan(templateId, request.name().trim());
    }

    @Override
    @Transactional
    public void archiveTemplate(String templateId) {
        WorkoutPlan template = findOwnedPlan(templateId);
        if (!template.isTemplate()) throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        template.setTemplate(false);
        template.setActive(false);
        template.setLastModifiedBy(SecurityUtils.getCurrentUserId());
        workoutPlanRepository.save(template);
    }

    private WorkoutPlan findOwnedPlan(String planId) {
        WorkoutPlan plan = workoutPlanRepository.findById(planId)
                .orElseThrow(() -> new BusinessException(WORKOUT_PLAN_NOT_FOUND));
        if (SecurityUtils.isAdmin()) return plan;
        if (!plan.getTrainer().getUser().getId().equals(SecurityUtils.getCurrentUserId())) {
            throw new BusinessException(WORKOUT_PLAN_FORBIDDEN);
        }
        return plan;
    }

    private String getCurrentTrainerId() {
        TrainerProfile trainer = trainerProfileRepository.findTrainerProfileByUserId(SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new BusinessException(TRAINER_PROFILE_NOT_FOUND));
        return trainer.getId();
    }
}
