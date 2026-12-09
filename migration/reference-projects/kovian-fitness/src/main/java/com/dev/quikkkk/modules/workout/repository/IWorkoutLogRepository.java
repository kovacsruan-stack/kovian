package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.WorkoutLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface IWorkoutLogRepository extends JpaRepository<WorkoutLog, String> {
    Page<WorkoutLog> findAllByCreatedBy(String userId, Pageable pageable);

    boolean existsByExecutionSessionIdAndWorkoutPlanExerciseId(String executionSessionId, String workoutPlanExerciseId);

    List<WorkoutLog> findByExecutionSessionIdOrderByWorkoutDateAsc(String executionSessionId);

    @Query("""
            SELECT wl FROM WorkoutLog wl
            JOIN wl.clientWorkoutPlan cwp
            WHERE cwp.client.id = :clientId
              AND wl.workoutDate >= :from
              AND wl.workoutDate < :to
            ORDER BY wl.workoutDate DESC
            """)
    Page<WorkoutLog> findByClientIdAndDateRange(
            @Param("clientId") String clientId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            Pageable pageable);

    @Query("""
            SELECT wl FROM WorkoutLog wl
            WHERE wl.clientWorkoutPlan.id = :assignmentId
            ORDER BY wl.workoutDate DESC
            """)
    Page<WorkoutLog> findByAssignmentId(@Param("assignmentId") String assignmentId, Pageable pageable);

    @Query("""
            SELECT wl FROM WorkoutLog wl
            WHERE wl.exercise.id = :exerciseId
            ORDER BY wl.workoutDate DESC
            """)
    Page<WorkoutLog> findByExerciseId(@Param("exerciseId") String exerciseId, Pageable pageable);

    @Query("""
            SELECT wl FROM WorkoutLog wl
            JOIN wl.clientWorkoutPlan cwp
            JOIN cwp.workoutPlan wp
            WHERE wl.exercise.id = :exerciseId
            AND wp.trainer.id = :trainerId
            ORDER BY wl.workoutDate DESC
            """)
    Page<WorkoutLog> findByExerciseIdAndTrainerId(
            @Param("exerciseId") String exerciseId,
            @Param("trainerId") String trainerId,
            Pageable pageable
    );

    @Query("""
            SELECT wl FROM WorkoutLog wl
            WHERE wl.clientWorkoutPlan.id = :assignmentId
            AND wl.exercise.id = :exerciseId
            ORDER BY wl.workoutDate DESC
            """)
    Page<WorkoutLog> findByAssignmentIdAndExerciseId(
            @Param("assignmentId") String assignmentId,
            @Param("exerciseId") String exerciseId,
            Pageable pageable
    );

    @Query("""
            SELECT wl FROM WorkoutLog wl
            WHERE wl.clientWorkoutPlan.id = :assignmentId
            AND (wl.workoutPlanExercise.id = :workoutPlanExerciseId
                 OR (wl.workoutPlanExercise IS NULL AND wl.exercise.id = :exerciseId))
            ORDER BY wl.workoutDate DESC
            """)
    Page<WorkoutLog> findByAssignmentAndPrescription(
            @Param("assignmentId") String assignmentId,
            @Param("workoutPlanExerciseId") String workoutPlanExerciseId,
            @Param("exerciseId") String exerciseId,
            Pageable pageable
    );

    @Query("""
            SELECT wl FROM WorkoutLog wl
            LEFT JOIN wl.workoutPlanExercise wpe
            WHERE wl.clientWorkoutPlan.id = :assignmentId
            AND wl.exercise.id = :exerciseId
            AND (wpe.id = :workoutPlanExerciseId OR wpe.id IS NULL)
            ORDER BY wl.workoutDate DESC
            """)
    Page<WorkoutLog> findRecentExecutionHistory(
            @Param("assignmentId") String assignmentId,
            @Param("workoutPlanExerciseId") String workoutPlanExerciseId,
            @Param("exerciseId") String exerciseId,
            Pageable pageable
    );

    @Query("""
            SELECT wl FROM WorkoutLog wl
            WHERE wl.workoutDate >= :from AND wl.workoutDate < :to
            ORDER BY wl.workoutDate DESC
            """)
    Page<WorkoutLog> findByDateRangeForAdmin(
            @Param("from") LocalDateTime fromDateTime,
            @Param("to") LocalDateTime toDateTime,
            Pageable pageable
    );

    @Query("""
            SELECT wl FROM WorkoutLog wl
            JOIN wl.clientWorkoutPlan cwp
            JOIN cwp.workoutPlan wp
            WHERE wp.trainer.id = :trainerId
            AND wl.workoutDate >= :from
            AND wl.workoutDate < :to
            ORDER BY wl.workoutDate DESC
            """)
    Page<WorkoutLog> findByDateRangeForTrainer(
            @Param("from") LocalDateTime fromDateTime,
            @Param("to") LocalDateTime toDateTime,
            @Param("trainerId") String id,
            Pageable pageable
    );

    @Query("""
            SELECT wl FROM WorkoutLog wl
            WHERE wl.workoutDate >= :from AND wl.workoutDate < :to
            AND wl.createdBy = :userId
            ORDER BY wl.workoutDate DESC
            """)
    Page<WorkoutLog> findByDateRangeAndUserId(
            @Param("from") LocalDateTime fromDateTime,
            @Param("to") LocalDateTime toDateTime,
            @Param("userId") String userId,
            Pageable pageable
    );
}
