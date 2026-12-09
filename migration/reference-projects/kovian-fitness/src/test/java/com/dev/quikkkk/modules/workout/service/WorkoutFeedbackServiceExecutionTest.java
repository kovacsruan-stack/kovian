package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.modules.notification.service.INotificationService;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.user.service.TrainerClientAccessPolicy;
import com.dev.quikkkk.modules.workout.dto.WorkoutFeedbackDto;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutExecutionSession;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.ITrainingSessionRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutExecutionSessionRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutFeedbackRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.service.impl.WorkoutFeedbackServiceImpl;
import com.dev.quikkkk.core.security.UserPrincipal;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkoutFeedbackServiceExecutionTest {

    @Mock IWorkoutFeedbackRepository feedbackRepository;
    @Mock IClientProfileRepository clientRepository;
    @Mock IWorkoutPlanRepository planRepository;
    @Mock IClientWorkoutPlanRepository assignmentRepository;
    @Mock ITrainingSessionRepository trainingSessionRepository;
    @Mock IWorkoutExecutionSessionRepository executionRepository;
    @Mock TrainerClientAccessPolicy accessPolicy;
    @Mock INotificationService notificationService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createsFeedbackBoundToCompletedExecutionAndInfersPlanAndClient() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        new UserPrincipal("client-user", "client@example.com", java.util.Set.of("CLIENT")),
                        null,
                        java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_CLIENT"))
                )
        );
        var client = ClientProfile.builder().id("client-1").build();
        var user = mock(User.class);
        when(user.getId()).thenReturn("trainer-user");
        var trainer = mock(TrainerProfile.class);
        when(trainer.getUser()).thenReturn(user);
        var plan = mock(WorkoutPlan.class);
        when(plan.getId()).thenReturn("plan-1");
        when(plan.getTrainer()).thenReturn(trainer);

        var assignment = ClientWorkoutPlan.builder()
                .id("assignment-1")
                .client(client)
                .workoutPlan(plan)
                .build();

        var execution = new WorkoutExecutionSession();
        execution.setId("execution-1");
        execution.setClientWorkoutPlan(assignment);
        execution.setStatus(WorkoutExecutionStatus.COMPLETED);

        when(clientRepository.findByUserId("client-user")).thenReturn(Optional.of(client));
        when(executionRepository.findById("execution-1")).thenReturn(Optional.of(execution));
        when(feedbackRepository.findFirstByExecutionSessionId("execution-1")).thenReturn(Optional.empty());
        when(feedbackRepository.save(any())).thenAnswer(invocation -> {
            var saved = (com.dev.quikkkk.modules.workout.entity.WorkoutFeedback) invocation.getArgument(0);
            saved.setId("feedback-1");
            return saved;
        });

        var service = new WorkoutFeedbackServiceImpl(
                feedbackRepository,
                clientRepository,
                planRepository,
                assignmentRepository,
                trainingSessionRepository,
                executionRepository,
                new com.dev.quikkkk.core.utils.SecurityUtils(),
                accessPolicy,
                notificationService);

        var request = new WorkoutFeedbackDto.Request(
                null, null, null, "execution-1", 5, null, null, "Muito bom.");

        var response = service.create(request);

        assertThat(response.executionSessionId()).isEqualTo("execution-1");
        assertThat(response.clientId()).isEqualTo("client-1");
        assertThat(response.workoutPlanId()).isEqualTo("plan-1");
        assertThat(response.rating()).isEqualTo(5);
        assertThat(response.comment()).isEqualTo("Muito bom.");
        verify(feedbackRepository).save(any());
        verify(notificationService).sendNotification(any());
    }
}
