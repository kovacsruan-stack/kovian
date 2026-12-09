package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface IClientWorkoutPlanRepository extends JpaRepository<ClientWorkoutPlan, String> {
    @Query("FROM ClientWorkoutPlan cwp WHERE cwp.status IN ('ASSIGNED', 'IN_PROGRESS')")
    Page<ClientWorkoutPlan> getAllAssignedPlans(Pageable pageable);

    @Query("FROM ClientWorkoutPlan cwp WHERE cwp.status IN ('ASSIGNED', 'IN_PROGRESS') AND cwp.workoutPlan.trainer.user.id = :trainerUserId")
    Page<ClientWorkoutPlan> getAllAssignedPlansByTrainerUserId(@Param("trainerUserId") String trainerUserId, Pageable pageable);

    @Query("""
            SELECT COUNT(cwp) > 0 FROM ClientWorkoutPlan cwp
            WHERE cwp.client.id = :clientId AND cwp.status NOT IN ('COMPLETED', 'CANCELLED')
            AND cwp.startDate IS NOT NULL
            AND cwp.startDate < :endDate
            AND (cwp.endDate IS NULL OR cwp.endDate > :startDate)
            """)
    boolean existsOverlappingAssignment(@Param("clientId") String clientId,
                                        @Param("startDate") LocalDateTime startDate,
                                        @Param("endDate") LocalDateTime endDate);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select cwp from ClientWorkoutPlan cwp where cwp.id = :id")
    Optional<ClientWorkoutPlan> findByIdForUpdate(@Param("id") String id);

    @EntityGraph(attributePaths = {"workoutPlan"})
    List<ClientWorkoutPlan> findByClientId(String id);

    List<ClientWorkoutPlan> findByStatusIn(List<com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus> statuses);
    boolean existsByClientIdAndWorkoutPlanId(String clientId, String workoutPlanId);

    @Query("""
            SELECT COUNT(cwp) > 0 FROM ClientWorkoutPlan cwp
            WHERE cwp.client.user.id = :userId
              AND cwp.workoutPlan.id = :workoutPlanId
              AND cwp.status IN ('ASSIGNED', 'IN_PROGRESS')
            """)
    boolean existsActiveAssignmentByClientUserIdAndWorkoutPlanId(
            @Param("userId") String userId,
            @Param("workoutPlanId") String workoutPlanId);

    @Query("""
            SELECT COUNT(cwp) > 0 FROM ClientWorkoutPlan cwp
            WHERE cwp.client.id = :clientId
              AND cwp.workoutPlan.trainer.user.id = :trainerUserId
              AND cwp.status IN ('ASSIGNED', 'IN_PROGRESS')
              AND cwp.endDate IS NOT NULL
              AND cwp.endDate > :after
              AND cwp.endDate < :before
            """)
    boolean existsActiveAssignmentExpiringBetween(
            @Param("clientId") String clientId,
            @Param("trainerUserId") String trainerUserId,
            @Param("after") LocalDateTime after,
            @Param("before") LocalDateTime before);

    @Query("""
            SELECT COUNT(cwp) > 0 FROM ClientWorkoutPlan cwp
            WHERE cwp.client.id = :clientId
              AND cwp.status IN ('ASSIGNED', 'IN_PROGRESS')
              AND cwp.endDate IS NOT NULL
              AND cwp.endDate > :after
              AND cwp.endDate < :before
            """)
    boolean existsActiveAssignmentExpiringBetween(
            @Param("clientId") String clientId,
            @Param("after") LocalDateTime after,
            @Param("before") LocalDateTime before);

    @Query("FROM ClientWorkoutPlan cwp WHERE cwp.client.id = :id AND cwp.status IN ('ASSIGNED', 'IN_PROGRESS')")
    List<ClientWorkoutPlan> findByClientIdAndActiveTrue(String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("FROM ClientWorkoutPlan cwp WHERE cwp.client.id = :clientId AND cwp.id = :assignmentId")
    Optional<ClientWorkoutPlan> findAssignmentByClientIdAndAssignmentId(String clientId, String assignmentId);

    @Query("FROM ClientWorkoutPlan cwp WHERE cwp.client.id = :clientId AND cwp.workoutPlan.trainer.user.id = :trainerUserId ORDER BY cwp.startDate ASC NULLS LAST, cwp.assignedDate ASC")
    List<ClientWorkoutPlan> findByClientIdAndTrainerUserIdOrderByStartDateAsc(
            @Param("clientId") String clientId,
            @Param("trainerUserId") String trainerUserId);
}
