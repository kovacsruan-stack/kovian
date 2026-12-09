package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.WorkoutPlanExercise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IWorkoutPlanExerciseRepository extends JpaRepository<WorkoutPlanExercise, String> {
    List<WorkoutPlanExercise> findByWorkoutPlanIdOrderByDayNumberAscOrderIndexAsc(String workoutPlanId);

    List<WorkoutPlanExercise> findByWorkoutPlanIdAndExerciseId(String workoutPlanId, String exerciseId);

    boolean existsByStructureNodeId(String structureNodeId);
}
