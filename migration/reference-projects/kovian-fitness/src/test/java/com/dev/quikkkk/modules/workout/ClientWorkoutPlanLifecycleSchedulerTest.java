package com.dev.quikkkk.modules.workout;

import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.scheduler.ClientWorkoutPlanLifecycleScheduler;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClientWorkoutPlanLifecycleSchedulerTest {

    @Test
    void shouldStartAssignmentWhenScheduledStartArrives() {
        IClientWorkoutPlanRepository repository = mock(IClientWorkoutPlanRepository.class);
        ClientWorkoutPlanLifecycleScheduler scheduler = new ClientWorkoutPlanLifecycleScheduler(repository);

        LocalDateTime start = LocalDateTime.now().minusMinutes(2);
        ClientWorkoutPlan assignment = assignment(ClientWorkoutStatus.ASSIGNED, start, null, 4);
        when(repository.findByStatusIn(List.of(ClientWorkoutStatus.ASSIGNED, ClientWorkoutStatus.IN_PROGRESS)))
                .thenReturn(List.of(assignment));

        scheduler.reconcileAssignmentLifecycles();

        assertEquals(ClientWorkoutStatus.IN_PROGRESS, assignment.getStatus());
        verify(repository).findByStatusIn(List.of(ClientWorkoutStatus.ASSIGNED, ClientWorkoutStatus.IN_PROGRESS));
    }

    @Test
    void shouldExpireAssignmentAtCalculatedPlanEndAndPreserveProgress() {
        IClientWorkoutPlanRepository repository = mock(IClientWorkoutPlanRepository.class);
        ClientWorkoutPlanLifecycleScheduler scheduler = new ClientWorkoutPlanLifecycleScheduler(repository);

        LocalDateTime start = LocalDateTime.now().minusWeeks(4).minusMinutes(1);
        ClientWorkoutPlan assignment = assignment(ClientWorkoutStatus.IN_PROGRESS, start, null, 4);
        assignment.setCompletionPercentage(62.5);
        when(repository.findByStatusIn(List.of(ClientWorkoutStatus.ASSIGNED, ClientWorkoutStatus.IN_PROGRESS)))
                .thenReturn(List.of(assignment));

        scheduler.reconcileAssignmentLifecycles();

        assertEquals(ClientWorkoutStatus.COMPLETED, assignment.getStatus());
        assertEquals(62.5, assignment.getCompletionPercentage());
        assertEquals(start.plusWeeks(4).withNano(0), assignment.getEndDate().withNano(0));
    }

    @Test
    void shouldUseExplicitEndDateWhenPresent() {
        IClientWorkoutPlanRepository repository = mock(IClientWorkoutPlanRepository.class);
        ClientWorkoutPlanLifecycleScheduler scheduler = new ClientWorkoutPlanLifecycleScheduler(repository);

        LocalDateTime start = LocalDateTime.now().minusWeeks(2);
        LocalDateTime explicitEnd = LocalDateTime.now().minusMinutes(1);
        ClientWorkoutPlan assignment = assignment(ClientWorkoutStatus.IN_PROGRESS, start, explicitEnd, 8);
        when(repository.findByStatusIn(List.of(ClientWorkoutStatus.ASSIGNED, ClientWorkoutStatus.IN_PROGRESS)))
                .thenReturn(List.of(assignment));

        scheduler.reconcileAssignmentLifecycles();

        assertEquals(ClientWorkoutStatus.COMPLETED, assignment.getStatus());
        assertEquals(explicitEnd, assignment.getEndDate());
    }

    private ClientWorkoutPlan assignment(
            ClientWorkoutStatus status,
            LocalDateTime start,
            LocalDateTime end,
            int durationWeeks) {
        WorkoutPlan plan = WorkoutPlan.builder().durationWeeks(durationWeeks).build();
        return ClientWorkoutPlan.builder()
                .workoutPlan(plan)
                .startDate(start)
                .endDate(end)
                .status(status)
                .completionPercentage(0.0)
                .build();
    }
}
