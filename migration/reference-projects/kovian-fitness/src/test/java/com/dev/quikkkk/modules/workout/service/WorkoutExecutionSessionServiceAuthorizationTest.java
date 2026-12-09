package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import com.dev.quikkkk.modules.workout.dto.request.StartWorkoutExecutionRequest;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutExecutionSession;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutExecutionSessionRepository;
import com.dev.quikkkk.modules.workout.service.impl.WorkoutExecutionSessionServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.dev.quikkkk.core.enums.ErrorCode.CLIENT_ASSIGNMENT_NOT_FOUND;
import static com.dev.quikkkk.core.enums.ErrorCode.WORKOUT_LOG_ACCESS_DENIED;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkoutExecutionSessionServiceAuthorizationTest {

    @Mock IWorkoutExecutionSessionRepository repository;
    @Mock IClientWorkoutPlanRepository assignmentRepository;
    @Mock ClientProfileUtils clientProfileUtils;
    @Mock com.dev.quikkkk.modules.workout.repository.IWorkoutLogRepository workoutLogRepository;
    @Mock com.dev.quikkkk.modules.workout.repository.IWorkoutLogSetRepository workoutLogSetRepository;
    @Mock com.dev.quikkkk.modules.workout.repository.IWorkoutFeedbackRepository workoutFeedbackRepository;
    @Mock com.dev.quikkkk.modules.workout.service.IClientWorkoutPlanService clientWorkoutPlanService;

    private StartWorkoutExecutionRequest request(String assignmentId, int week, int session) {
        StartWorkoutExecutionRequest request = new StartWorkoutExecutionRequest();
        request.setAssignmentId(assignmentId);
        request.setWeekNumber(week);
        request.setSessionNumber(session);
        return request;
    }

    @Test
    void clientCannotStartExecutionUsingAnotherClientsAssignment() {
        ClientProfile current = ClientProfile.builder().id("client-a").build();
        when(clientProfileUtils.getCurrentClientProfile()).thenReturn(current);
        when(assignmentRepository.findAssignmentByClientIdAndAssignmentId("client-a", "assignment-b"))
                .thenReturn(Optional.empty());

        var service = new WorkoutExecutionSessionServiceImpl(repository, assignmentRepository, clientProfileUtils, workoutLogRepository, workoutLogSetRepository, workoutFeedbackRepository, clientWorkoutPlanService);

        assertThatThrownBy(() -> service.start(request("assignment-b", 1, 1)))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", CLIENT_ASSIGNMENT_NOT_FOUND);

        verifyNoInteractions(repository);
    }

    @Test
    void clientCannotReadOrMutateAnotherClientsExecution() {
        ClientProfile current = ClientProfile.builder().id("client-a").build();
        ClientProfile other = ClientProfile.builder().id("client-b").build();
        ClientWorkoutPlan assignment = ClientWorkoutPlan.builder().id("assignment-b").client(other).build();
        WorkoutExecutionSession session = new WorkoutExecutionSession();
        session.setId("execution-b");
        session.setClientWorkoutPlan(assignment);

        when(clientProfileUtils.getCurrentClientProfile()).thenReturn(current);
        when(repository.findById("execution-b")).thenReturn(Optional.of(session));
        when(repository.findByIdForUpdate("execution-b")).thenReturn(Optional.of(session));

        var service = new WorkoutExecutionSessionServiceImpl(repository, assignmentRepository, clientProfileUtils, workoutLogRepository, workoutLogSetRepository, workoutFeedbackRepository, clientWorkoutPlanService);

        assertThatThrownBy(() -> service.get("execution-b"))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", WORKOUT_LOG_ACCESS_DENIED);

        assertThatThrownBy(() -> service.pause("execution-b"))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", WORKOUT_LOG_ACCESS_DENIED);
    }

    @Test
    void staleExecutionsAreClosedWithoutCreatingNewHistory() {
        var stale = new WorkoutExecutionSession();
        stale.setId("execution-stale");
        stale.setStatus(com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus.ACTIVE);

        when(repository.findStaleActiveSessions(any())).thenReturn(List.of(stale));
        when(repository.findStalePausedSessions(any())).thenReturn(List.of());

        var service = new WorkoutExecutionSessionServiceImpl(
                repository, assignmentRepository, clientProfileUtils,
                workoutLogRepository, workoutLogSetRepository, workoutFeedbackRepository, clientWorkoutPlanService);

        int recovered = service.recoverStaleExecutions(
                java.time.LocalDateTime.now().minusHours(3),
                java.time.LocalDateTime.now().minusHours(24));

        org.assertj.core.api.Assertions.assertThat(recovered).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(stale.getStatus())
                .isEqualTo(com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus.ABANDONED);
        org.assertj.core.api.Assertions.assertThat(stale.getCompletedAt()).isNotNull();
    }

    @Test
    void completionPercentageIsRefreshedFromDistinctCompletedExecutionSlots() {
        ClientProfile current = ClientProfile.builder().id("client-a").build();
        var plan = com.dev.quikkkk.modules.workout.entity.WorkoutPlan.builder()
                .id("plan-a").durationWeeks(4).sessionsPerWeek(3).build();
        ClientWorkoutPlan assignment = ClientWorkoutPlan.builder()
                .id("assignment-a").client(current).workoutPlan(plan).build();
        assignment.setStatus(com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus.IN_PROGRESS);
        assignment.setStartDate(java.time.LocalDateTime.now().minusDays(2));

        WorkoutExecutionSession session = new WorkoutExecutionSession();
        session.setId("execution-a");
        session.setClientWorkoutPlan(assignment);
        session.setWeekNumber(1);
        session.setSessionNumber(1);
        session.setStatus(com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus.ACTIVE);
        session.setElapsedSeconds(10);

        when(clientProfileUtils.getCurrentClientProfile()).thenReturn(current);
        when(repository.findByIdForUpdate("execution-a")).thenReturn(Optional.of(session));
        when(assignmentRepository.findByIdForUpdate("assignment-a")).thenReturn(Optional.of(assignment));
        var completed = new WorkoutExecutionSession();
        completed.setClientWorkoutPlan(assignment);
        completed.setWeekNumber(1);
        completed.setSessionNumber(1);
        completed.setStatus(com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus.COMPLETED);
        when(repository.findByClientWorkoutPlanIdAndStatusOrderByCompletedAtAsc(
                "assignment-a", com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus.COMPLETED))
                .thenReturn(java.util.List.of(completed, completed));

        var request = new com.dev.quikkkk.modules.workout.dto.request.CompleteWorkoutExecutionRequest();
        request.setElapsedSeconds(30);
        request.setFeedbackRating(5);
        request.setFeedbackNote("Ótimo");

        var service = new WorkoutExecutionSessionServiceImpl(
                repository, assignmentRepository, clientProfileUtils,
                workoutLogRepository, workoutLogSetRepository, workoutFeedbackRepository, clientWorkoutPlanService);

        service.complete("execution-a", request);

        assertThat(assignment.getCompletionPercentage()).isEqualTo(100.0 / 12.0);
        verify(assignmentRepository).save(assignment);
    }

    @Test
    void startingSameOpenSlotReusesExistingExecutionInsteadOfCreatingAnother() {
        ClientProfile current = ClientProfile.builder().id("client-a").build();
        var plan = com.dev.quikkkk.modules.workout.entity.WorkoutPlan.builder()
                .id("plan-a").durationWeeks(4).sessionsPerWeek(3).build();
        ClientWorkoutPlan assignment = ClientWorkoutPlan.builder()
                .id("assignment-a").client(current).workoutPlan(plan).build();
        WorkoutExecutionSession existing = new WorkoutExecutionSession();
        existing.setId("execution-a");
        existing.setClientWorkoutPlan(assignment);
        existing.setStatus(com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus.ACTIVE);
        existing.setWeekNumber(1);
        existing.setSessionNumber(1);

        when(clientProfileUtils.getCurrentClientProfile()).thenReturn(current);
        when(assignmentRepository.findAssignmentByClientIdAndAssignmentId("client-a", "assignment-a"))
                .thenReturn(Optional.of(assignment));
        when(repository.findOpenSessions(eq("assignment-a"), eq(1), eq(1), anyList()))
                .thenReturn(List.of(existing));

        var service = new WorkoutExecutionSessionServiceImpl(
                repository, assignmentRepository, clientProfileUtils,
                workoutLogRepository, workoutLogSetRepository, workoutFeedbackRepository,
                clientWorkoutPlanService);

        service.start(request("assignment-a", 1, 1));

        verify(repository, never()).save(any());
    }
}
