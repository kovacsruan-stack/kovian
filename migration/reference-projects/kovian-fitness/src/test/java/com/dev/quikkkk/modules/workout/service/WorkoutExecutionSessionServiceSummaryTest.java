package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.user.utils.ClientProfileUtils;
import com.dev.quikkkk.modules.workout.dto.response.EffectiveWorkoutPlanExerciseResponse;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutExecutionSession;
import com.dev.quikkkk.modules.workout.entity.WorkoutLog;
import com.dev.quikkkk.modules.workout.entity.WorkoutLogSet;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutFeedback;
import com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutExecutionSessionRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogSetRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutFeedbackRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkoutExecutionSessionServiceSummaryTest {

    @Mock IWorkoutExecutionSessionRepository repository;
    @Mock IClientWorkoutPlanRepository assignmentRepository;
    @Mock ClientProfileUtils clientProfileUtils;
    @Mock IWorkoutLogRepository workoutLogRepository;
    @Mock IWorkoutLogSetRepository workoutLogSetRepository;
    @Mock IWorkoutFeedbackRepository workoutFeedbackRepository;
    @Mock IClientWorkoutPlanService clientWorkoutPlanService;

    @Test
    void summaryCalculatesSessionAdherenceVolumeRpeAndPreviousProgression() {
        var client = com.dev.quikkkk.modules.user.entity.ClientProfile.builder()
                .id("client-1")
                .build();
        var trainer = com.dev.quikkkk.modules.user.entity.TrainerProfile.builder()
                .id("trainer-1")
                .build();
        var plan = WorkoutPlan.builder().id("plan-1").name("Plano").trainer(trainer).build();
        var assignment = ClientWorkoutPlan.builder()
                .id("assignment-1").client(client).workoutPlan(plan).build();

        var current = new WorkoutExecutionSession();
        current.setId("execution-current");
        current.setClientWorkoutPlan(assignment);
        current.setWeekNumber(1);
        current.setSessionNumber(1);
        current.setStatus(WorkoutExecutionStatus.COMPLETED);
        current.setCompletedAt(LocalDateTime.now());

        var previous = new WorkoutExecutionSession();
        previous.setId("execution-previous");
        previous.setClientWorkoutPlan(assignment);
        previous.setStatus(WorkoutExecutionStatus.COMPLETED);
        previous.setCompletedAt(current.getCompletedAt().minusDays(7));

        var exercise = Exercise.builder().id("exercise-1").name("Agachamento").build();
        var prescription = WorkoutPlanExercise.builder()
                .id("wpe-1").workoutPlan(plan).exercise(exercise).dayNumber(1).orderIndex(0).build();

        var effective = EffectiveWorkoutPlanExerciseResponse.builder().basePrescription(
                com.dev.quikkkk.modules.workout.dto.response.WorkoutPlanExerciseResponse.builder().id("wpe-1").build()
        ).build();

        var log = WorkoutLog.builder().id("log-current").clientWorkoutPlan(assignment).exercise(exercise).workoutPlanExercise(prescription).build();
        var set = new WorkoutLogSet();
        set.setWorkoutLog(log);
        set.setSetNumber(1);
        set.setRepsCompleted(10);
        set.setWeightUsed(new BigDecimal("50"));
        set.setRpe(new BigDecimal("8"));

        var previousLog = WorkoutLog.builder().id("log-previous").clientWorkoutPlan(assignment).exercise(exercise).workoutPlanExercise(prescription).build();
        var previousSet = new WorkoutLogSet();
        previousSet.setWorkoutLog(previousLog);
        previousSet.setSetNumber(1);
        previousSet.setRepsCompleted(10);
        previousSet.setWeightUsed(new BigDecimal("40"));

        when(clientProfileUtils.getCurrentClientProfile()).thenReturn(client);
        when(repository.findById("execution-current")).thenReturn(Optional.of(current));
        when(clientWorkoutPlanService.getAssignmentPrescription("assignment-1", 1, 1))
                .thenReturn(List.of(effective));
        when(workoutLogRepository.findByExecutionSessionIdOrderByWorkoutDateAsc("execution-current"))
                .thenReturn(List.of(log));
        when(workoutLogRepository.findByExecutionSessionIdOrderByWorkoutDateAsc("execution-previous"))
                .thenReturn(List.of(previousLog));
        when(workoutLogSetRepository.findByWorkoutLogIdOrderBySetNumberAsc("log-current"))
                .thenReturn(List.of(set));

        when(workoutLogSetRepository.findByWorkoutLogIdInOrderByWorkoutLogIdAscSetNumberAsc(anyList()))
                .thenReturn(List.of(previousSet));
        when(repository.findFirstByClientWorkoutPlanIdAndStatusAndCompletedAtBeforeOrderByCompletedAtDesc(
                eq("assignment-1"), eq(WorkoutExecutionStatus.COMPLETED), any(LocalDateTime.class)))
                .thenReturn(Optional.of(previous));

        var linkedFeedback = new WorkoutFeedback();
        linkedFeedback.setRating(4);
        linkedFeedback.setComment("Sessão boa.");
        when(workoutFeedbackRepository.findFirstByExecutionSessionId("execution-current"))
                .thenReturn(Optional.of(linkedFeedback));

        var service = new com.dev.quikkkk.modules.workout.service.impl.WorkoutExecutionSessionServiceImpl(
                repository, assignmentRepository, clientProfileUtils,
                workoutLogRepository, workoutLogSetRepository, workoutFeedbackRepository, clientWorkoutPlanService);

        var summary = service.summary("execution-current");

        assertThat(summary.getPrescribedExercises()).isEqualTo(1);
        assertThat(summary.getCompletedExercises()).isEqualTo(1);
        assertThat(summary.getCompletedSets()).isEqualTo(1);
        assertThat(summary.getTotalReps()).isEqualTo(10);
        assertThat(summary.getTotalVolumeKg()).isEqualByComparingTo("500.00");
        assertThat(summary.getAverageRpe()).isEqualByComparingTo("8.0");
        assertThat(summary.getSessionAdherencePercent()).isEqualByComparingTo("100.0");
        assertThat(summary.getPreviousTotalVolumeKg()).isEqualByComparingTo("400.00");
        assertThat(summary.getVolumeChangePercent()).isEqualByComparingTo("25.0");
        assertThat(summary.getFeedbackRating()).isEqualTo(4);
        assertThat(summary.getFeedbackNote()).isEqualTo("Sessão boa.");
    }
}
