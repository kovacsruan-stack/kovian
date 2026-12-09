package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.WorkoutLogSet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IWorkoutLogSetRepository extends JpaRepository<WorkoutLogSet, String> {
    List<WorkoutLogSet> findByWorkoutLogIdOrderBySetNumberAsc(String workoutLogId);
    List<WorkoutLogSet> findByWorkoutLogIdInOrderByWorkoutLogIdAscSetNumberAsc(List<String> workoutLogIds);
    boolean existsByWorkoutLogIdAndSetNumber(String workoutLogId, Integer setNumber);
    boolean existsByWorkoutLogIdAndSetNumberAndIdNot(String workoutLogId, Integer setNumber, String id);
}
