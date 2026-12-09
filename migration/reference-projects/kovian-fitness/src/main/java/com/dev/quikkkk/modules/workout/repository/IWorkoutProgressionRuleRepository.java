package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.WorkoutProgressionRule;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IWorkoutProgressionRuleRepository extends JpaRepository<WorkoutProgressionRule, String> {
    List<WorkoutProgressionRule> findByWorkoutPlanExerciseIdOrderByWeekNumberAsc(String workoutPlanExerciseId);
    List<WorkoutProgressionRule> findByWorkoutPlanExerciseIdIn(List<String> workoutPlanExerciseIds);
    List<WorkoutProgressionRule> findByWorkoutPlanExerciseIdInAndWeekNumber(List<String> workoutPlanExerciseIds, Integer weekNumber);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select r from WorkoutProgressionRule r
            where r.workoutPlanExercise.id = :exerciseId
              and r.weekNumber = :weekNumber
            """)
    Optional<WorkoutProgressionRule> findByWorkoutPlanExerciseIdAndWeekNumberForUpdate(
            @Param("exerciseId") String workoutPlanExerciseId,
            @Param("weekNumber") Integer weekNumber);

    Optional<WorkoutProgressionRule> findByWorkoutPlanExerciseIdAndWeekNumber(String workoutPlanExerciseId, Integer weekNumber);
    void deleteByWorkoutPlanExerciseIdAndWeekNumber(String workoutPlanExerciseId, Integer weekNumber);
}
