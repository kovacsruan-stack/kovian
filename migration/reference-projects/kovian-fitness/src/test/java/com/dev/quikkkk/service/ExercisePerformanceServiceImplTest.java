package com.dev.quikkkk.service;

import com.dev.quikkkk.modules.workout.dto.response.ExercisePerformanceResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutLogResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutLogSetResponse;
import com.dev.quikkkk.modules.workout.dto.response.WorkoutPerformanceHistoryResponse;
import com.dev.quikkkk.modules.workout.dto.response.ExerciseShortResponse;
import com.dev.quikkkk.modules.workout.service.IWorkoutLogService;
import com.dev.quikkkk.modules.workout.service.impl.ExercisePerformanceServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExercisePerformanceServiceImplTest {

    @Mock
    private IWorkoutLogService workoutLogService;

    @Test
    void getExercisePerformanceAggregatesSetsAndCalculatesTrendAndEstimatedOneRepMax() {
        String assignmentId = "assignment-1";
        String exerciseId = "exercise-1";
        ExerciseShortResponse exercise = new ExerciseShortResponse(
                exerciseId, "Supino reto com barra",
                com.dev.quikkkk.modules.workout.enums.ExerciseCategory.STRENGTH,
                com.dev.quikkkk.modules.workout.enums.MuscleGroup.CHEST,
                null);

        WorkoutLogResponse oldLog = new WorkoutLogResponse(
                "log-old", exercise, "prescription-1",
                LocalDateTime.now().minusDays(7), 2, 10, 20.0, null, null, null, null);
        WorkoutLogResponse newLog = new WorkoutLogResponse(
                "log-new", exercise, "prescription-1",
                LocalDateTime.now(), 2, 10, 25.0, null, null, null, null);

        WorkoutLogSetResponse oldSet1 = set("old-1", "log-old", 1, 10, "20.00", "7.0", 2);
        WorkoutLogSetResponse oldSet2 = set("old-2", "log-old", 2, 10, "20.00", "7.0", 2);
        WorkoutLogSetResponse newSet1 = set("new-1", "log-new", 1, 10, "25.00", "7.5", 1);
        WorkoutLogSetResponse newSet2 = set("new-2", "log-new", 2, 10, "25.00", "7.5", 1);

        when(workoutLogService.getPerformanceHistory(assignmentId, exerciseId, 12))
                .thenReturn(List.of(
                        WorkoutPerformanceHistoryResponse.builder().log(newLog).sets(List.of(newSet1, newSet2)).build(),
                        WorkoutPerformanceHistoryResponse.builder().log(oldLog).sets(List.of(oldSet1, oldSet2)).build()
                ));

        ExercisePerformanceResponse response =
                new ExercisePerformanceServiceImpl(workoutLogService)
                        .getExercisePerformance(assignmentId, exerciseId, 12);

        assertThat(response.getSessionsAnalyzed()).isEqualTo(2);
        assertThat(response.getSetsAnalyzed()).isEqualTo(4);
        assertThat(response.getRepsAnalyzed()).isEqualTo(40);
        assertThat(response.getTotalVolumeKg()).isEqualByComparingTo("900.00");
        assertThat(response.getBestLoadKg()).isEqualByComparingTo("25.00");
        assertThat(response.getBestVolumeKg()).isEqualByComparingTo("500.00");
        assertThat(response.getPerformanceTrend()).isEqualTo("UP");
        assertThat(response.getLoadChangePercent()).isEqualByComparingTo("25.00");
        assertThat(response.getVolumeChangePercent()).isEqualByComparingTo("25.00");
        assertThat(response.getBestEstimatedOneRepMaxKg()).isEqualByComparingTo("33.33");
        assertThat(response.getSessions()).hasSize(2);
    }

    private WorkoutLogSetResponse set(String id, String logId, int number, int reps, String load, String rpe, int rir) {
        return WorkoutLogSetResponse.builder()
                .id(id).workoutLogId(logId).setNumber(number)
                .repsCompleted(reps).weightUsed(new BigDecimal(load))
                .rpe(new BigDecimal(rpe)).rir(rir).build();
    }
}
