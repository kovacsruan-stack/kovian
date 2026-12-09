package com.dev.quikkkk.service;

import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.workout.dto.request.ProgressionAnalysisRequest;
import com.dev.quikkkk.modules.workout.dto.response.ProgressionAnalysisResponse;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.entity.WorkoutLog;
import com.dev.quikkkk.modules.workout.entity.WorkoutLogSet;
import com.dev.quikkkk.modules.workout.entity.MovementEvidence;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus;
import com.dev.quikkkk.modules.workout.enums.ExerciseCategory;
import com.dev.quikkkk.modules.workout.enums.MuscleGroup;
import com.dev.quikkkk.modules.workout.enums.ProgressionStrategy;
import com.dev.quikkkk.modules.workout.repository.IClientWorkoutPlanRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutLogSetRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutPlanExerciseRepository;
import com.dev.quikkkk.modules.workout.service.impl.ProgressionAnalysisServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgressionAnalysisServiceImplTest {

    @Mock
    private IWorkoutPlanExerciseRepository planExerciseRepository;
    @Mock
    private IClientWorkoutPlanRepository assignmentRepository;
    @Mock
    private IWorkoutLogRepository workoutLogRepository;
    @Mock
    private IWorkoutLogSetRepository logSetRepository;
    @Test
    void analyze_UsesBatchSetQueryAndReturnsPerformanceTrend() {
        String planId = "plan-1";
        String assignmentId = "assignment-1";
        String prescriptionId = "prescription-1";
        String exerciseId = "exercise-1";

        Exercise exercise = Exercise.builder()
                .id(exerciseId)
                .name("Supino")
                .category(ExerciseCategory.STRENGTH)
                .primaryMuscleGroup(MuscleGroup.CHEST)
                .active(true)
                .build();

        WorkoutPlan plan = WorkoutPlan.builder()
                .id(planId)
                .durationWeeks(8)
                .sessionsPerWeek(4)
                .build();

        WorkoutPlanExercise prescription = WorkoutPlanExercise.builder()
                .id(prescriptionId)
                .workoutPlan(plan)
                .exercise(exercise)
                .sets(3)
                .reps(10)
                .minReps(8)
                .maxReps(10)
                .targetLoadKg(new BigDecimal("20.00"))
                .progressionStrategy(ProgressionStrategy.ADD_LOAD)
                .progressionValue(new BigDecimal("2.50"))
                .dayNumber(1)
                .orderIndex(0)
                .build();

        ClientWorkoutPlan assignment = ClientWorkoutPlan.builder()
                .id(assignmentId)
                .workoutPlan(plan)
                .status(ClientWorkoutStatus.IN_PROGRESS)
                .build();

        WorkoutLog oldest = WorkoutLog.builder()
                .id("log-oldest")
                .clientWorkoutPlan(assignment)
                .exercise(exercise)
                .workoutPlanExercise(prescription)
                .workoutDate(LocalDateTime.now().minusDays(7))
                .build();

        WorkoutLog latest = WorkoutLog.builder()
                .id("log-latest")
                .clientWorkoutPlan(assignment)
                .exercise(exercise)
                .workoutPlanExercise(prescription)
                .workoutDate(LocalDateTime.now())
                .build();

        WorkoutLogSet oldestSet1 = set(oldest, 1, 10, "20.00", "7.0", 2);
        WorkoutLogSet oldestSet2 = set(oldest, 2, 10, "20.00", "7.0", 2);
        WorkoutLogSet latestSet1 = set(latest, 1, 10, "25.00", "7.5", 1);
        WorkoutLogSet latestSet2 = set(latest, 2, 10, "25.00", "7.5", 1);

        when(planExerciseRepository.findById(prescriptionId)).thenReturn(Optional.of(prescription));
        when(assignmentRepository.findById(assignmentId)).thenReturn(Optional.of(assignment));
        when(workoutLogRepository.findRecentExecutionHistory(
                any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(latest, oldest)));
        when(logSetRepository.findByWorkoutLogIdInOrderByWorkoutLogIdAscSetNumberAsc(
                List.of("log-latest", "log-oldest")))
                .thenReturn(List.of(latestSet1, latestSet2, oldestSet1, oldestSet2));

        ProgressionAnalysisServiceImpl service = new ProgressionAnalysisServiceImpl(
                planExerciseRepository, assignmentRepository, workoutLogRepository, logSetRepository);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::isAdmin).thenReturn(true);

            ProgressionAnalysisResponse response = service.analyze(request(prescriptionId, assignmentId));

            assertThat(response.getSessionsAnalyzed()).isEqualTo(2);
            assertThat(response.getSetsAnalyzed()).isEqualTo(4);
            assertThat(response.getLatestAverageLoadKg()).isEqualByComparingTo("25.00");
            assertThat(response.getOldestAverageLoadKg()).isEqualByComparingTo("20.00");
            assertThat(response.getLatestVolumeKg()).isEqualByComparingTo("500.00");
            assertThat(response.getOldestVolumeKg()).isEqualByComparingTo("400.00");
            assertThat(response.getLoadChangePercent()).isEqualByComparingTo("25.00");
            assertThat(response.getVolumeChangePercent()).isEqualByComparingTo("25.00");
            assertThat(response.getPerformanceTrend()).isEqualTo("UP");
            assertThat(response.getSuggestedLoadKg()).isEqualByComparingTo("22.50");
            assertThat(response.isEligible()).isTrue();
        }

        verify(logSetRepository).findByWorkoutLogIdInOrderByWorkoutLogIdAscSetNumberAsc(
                List.of("log-latest", "log-oldest"));
        verify(logSetRepository, never()).findByWorkoutLogIdOrderBySetNumberAsc(any());
    }


    @Test
    void analyze_BlocksProgressionWhenLatestMovementEvidenceIsUnsafe() {
        WorkoutPlan plan = WorkoutPlan.builder().id("plan-2").durationWeeks(8).sessionsPerWeek(3).build();
        Exercise exercise = Exercise.builder().id("exercise-2").name("Agachamento").category(ExerciseCategory.STRENGTH).primaryMuscleGroup(MuscleGroup.QUADS).active(true).build();
        WorkoutPlanExercise prescription = WorkoutPlanExercise.builder().id("prescription-2").workoutPlan(plan).exercise(exercise).sets(3).reps(10).minReps(8).maxReps(10).targetLoadKg(new BigDecimal("60.00")).progressionStrategy(ProgressionStrategy.ADD_LOAD).progressionValue(new BigDecimal("2.50")).build();
        ClientWorkoutPlan assignment = ClientWorkoutPlan.builder().id("assignment-2").workoutPlan(plan).status(ClientWorkoutStatus.IN_PROGRESS).build();
        WorkoutLog latest = WorkoutLog.builder().id("log-latest-2").clientWorkoutPlan(assignment).exercise(exercise).workoutPlanExercise(prescription).workoutDate(LocalDateTime.now()).build();
        MovementEvidence evidence = new MovementEvidence();
        evidence.setWorkoutLog(latest); evidence.setExercise(exercise); evidence.setSchemaVersion(1); evidence.setCapturedAt(LocalDateTime.now());
        evidence.setRepetitions(10); evidence.setRomDegrees(80.0); evidence.setConfidence(0.60); evidence.setSampleCount(100); evidence.setValidSampleRatio(0.90); evidence.setQuality("FAIR"); evidence.setSource("browser-pose");
        latest.setMovementEvidence(evidence);
        when(planExerciseRepository.findById("prescription-2")).thenReturn(Optional.of(prescription));
        when(assignmentRepository.findById("assignment-2")).thenReturn(Optional.of(assignment));
        when(workoutLogRepository.findRecentExecutionHistory(any(), any(), any(), any())).thenReturn(new PageImpl<>(List.of(latest)));
        when(logSetRepository.findByWorkoutLogIdInOrderByWorkoutLogIdAscSetNumberAsc(List.of("log-latest-2"))).thenReturn(List.of(set(latest, 1, 10, "60.00", "7.0", 2)));

        ProgressionAnalysisServiceImpl service = new ProgressionAnalysisServiceImpl(planExerciseRepository, assignmentRepository, workoutLogRepository, logSetRepository);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::isAdmin).thenReturn(true);
            ProgressionAnalysisResponse response = service.analyze(request("prescription-2", "assignment-2"));
            assertThat(response.isEligible()).isFalse();
            assertThat(response.getAction()).isEqualTo("MOVEMENT_LOW_CONFIDENCE");
            assertThat(response.getSuggestedLoadKg()).isNull();
        }
    }

    private ProgressionAnalysisRequest request(String prescriptionId, String assignmentId) {
        ProgressionAnalysisRequest request = new ProgressionAnalysisRequest();
        request.setWorkoutPlanExerciseId(prescriptionId);
        request.setAssignmentId(assignmentId);
        request.setSessionsLimit(5);
        return request;
    }

    private WorkoutLogSet set(
            WorkoutLog log, int number, int reps, String load, String rpe, int rir) {
        WorkoutLogSet set = new WorkoutLogSet();
        set.setWorkoutLog(log);
        set.setSetNumber(number);
        set.setRepsCompleted(reps);
        set.setWeightUsed(new BigDecimal(load));
        set.setRpe(new BigDecimal(rpe));
        set.setRir(rir);
        return set;
    }
}
