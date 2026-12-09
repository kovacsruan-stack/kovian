package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.ProgressionSuggestion;
import com.dev.quikkkk.modules.workout.enums.ProgressionSuggestionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface IProgressionSuggestionRepository extends JpaRepository<ProgressionSuggestion, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProgressionSuggestion p where p.id = :id")
    java.util.Optional<ProgressionSuggestion> findByIdForUpdate(@Param("id") String id);

    List<ProgressionSuggestion> findByAssignmentIdOrderByCreatedDateDesc(String assignmentId);
    List<ProgressionSuggestion> findByWorkoutPlanExerciseIdAndAssignmentIdAndStatus(
            String workoutPlanExerciseId, String assignmentId, ProgressionSuggestionStatus status);
}
