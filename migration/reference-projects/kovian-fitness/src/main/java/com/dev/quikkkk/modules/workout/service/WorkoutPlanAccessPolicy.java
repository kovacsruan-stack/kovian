package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component("workoutPlanAccessPolicy")
@RequiredArgsConstructor
public class WorkoutPlanAccessPolicy {
    private final IWorkoutPlanRepository workoutPlanRepository;

    @Transactional(readOnly = true)
    public boolean isOwner(UserPrincipal principal, String planId) {
        if (principal == null || planId == null || planId.isBlank()) return false;
        if (principal.roles().contains("ADMIN")) return true;
        if (!principal.roles().contains("TRAINER")) return false;
        WorkoutPlan plan = workoutPlanRepository.findById(planId).orElse(null);
        return plan != null
                && plan.getTrainer() != null
                && plan.getTrainer().getUser() != null
                && principal.id().equals(plan.getTrainer().getUser().getId());
    }

    public void assertOwner(UserPrincipal principal, String planId) {
        if (!isOwner(principal, planId)) throw new BusinessException(ErrorCode.WORKOUT_PLAN_FORBIDDEN);
    }
}
