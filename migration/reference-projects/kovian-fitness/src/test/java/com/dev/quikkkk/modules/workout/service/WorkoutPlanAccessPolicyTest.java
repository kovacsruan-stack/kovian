package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WorkoutPlanAccessPolicyTest {
    private final IWorkoutPlanRepository repository = mock(IWorkoutPlanRepository.class);
    private final WorkoutPlanAccessPolicy policy = new WorkoutPlanAccessPolicy(repository);

    @Test
    void allowsOwningTrainer() {
        User user = mock(User.class);
        when(user.getId()).thenReturn("trainer-user");
        TrainerProfile trainer = mock(TrainerProfile.class);
        when(trainer.getUser()).thenReturn(user);
        WorkoutPlan plan = mock(WorkoutPlan.class);
        when(plan.getTrainer()).thenReturn(trainer);
        when(repository.findById("plan-1")).thenReturn(Optional.of(plan));

        assertTrue(policy.isOwner(new UserPrincipal("trainer-user", "trainer@example.com", Set.of("TRAINER")), "plan-1"));
    }

    @Test
    void deniesDifferentTrainer() {
        User user = mock(User.class);
        when(user.getId()).thenReturn("owner-user");
        TrainerProfile trainer = mock(TrainerProfile.class);
        when(trainer.getUser()).thenReturn(user);
        WorkoutPlan plan = mock(WorkoutPlan.class);
        when(plan.getTrainer()).thenReturn(trainer);
        when(repository.findById("plan-1")).thenReturn(Optional.of(plan));

        assertFalse(policy.isOwner(new UserPrincipal("other-user", "other@example.com", Set.of("TRAINER")), "plan-1"));
    }

    @Test
    void allowsAdminWithoutLoadingPlan() {
        assertTrue(policy.isOwner(new UserPrincipal("admin-user", "admin@example.com", Set.of("ADMIN")), "plan-1"));
        verifyNoInteractions(repository);
    }

    @Test
    void deniesMissingPrincipalAndPlan() {
        assertFalse(policy.isOwner(null, "plan-1"));
        assertFalse(policy.isOwner(new UserPrincipal("trainer-user", "trainer@example.com", Set.of("TRAINER")), " "));
        verifyNoInteractions(repository);
    }
}
