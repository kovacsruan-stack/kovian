package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.WorkoutExecutionSession;
import com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IWorkoutExecutionSessionRepository extends JpaRepository<WorkoutExecutionSession, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from WorkoutExecutionSession s where s.id = :id")
    Optional<WorkoutExecutionSession> findByIdForUpdate(@Param("id") String id);

    List<WorkoutExecutionSession> findByClientWorkoutPlanIdAndStatusOrderByCompletedAtAsc(
            String assignmentId,
            WorkoutExecutionStatus status);

    Optional<WorkoutExecutionSession> findFirstByClientWorkoutPlanIdAndStatusAndCompletedAtBeforeOrderByCompletedAtDesc(
            String assignmentId,
            WorkoutExecutionStatus status,
            LocalDateTime before);

    @Query("""
        select s from WorkoutExecutionSession s
        where s.clientWorkoutPlan.id = :assignmentId
          and s.weekNumber = :weekNumber
          and s.sessionNumber = :sessionNumber
          and s.status in :statuses
        order by s.startedAt desc
        """)
    List<WorkoutExecutionSession> findOpenSessions(
            @Param("assignmentId") String assignmentId,
            @Param("weekNumber") Integer weekNumber,
            @Param("sessionNumber") Integer sessionNumber,
            @Param("statuses") List<WorkoutExecutionStatus> statuses);


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select s from WorkoutExecutionSession s
        where s.status = 'ACTIVE'
          and coalesce(s.lastHeartbeatAt, s.startedAt) < :cutoff
        order by s.startedAt asc
        """)
    List<WorkoutExecutionSession> findStaleActiveSessions(@Param("cutoff") LocalDateTime cutoff);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select s from WorkoutExecutionSession s
        where s.status = 'PAUSED'
          and coalesce(s.lastHeartbeatAt, s.startedAt) < :cutoff
        order by s.startedAt asc
        """)
    List<WorkoutExecutionSession> findStalePausedSessions(@Param("cutoff") LocalDateTime cutoff);

    @Query("""
        select s from WorkoutExecutionSession s
        where s.clientWorkoutPlan.client.id = :clientId
          and s.status = 'COMPLETED'
          and s.completedAt >= :from
          and s.completedAt < :to
        order by s.completedAt desc
        """)
    Page<WorkoutExecutionSession> findCompletedByClientIdAndDateRange(
            @Param("clientId") String clientId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            Pageable pageable);

    @Query("""
        select s from WorkoutExecutionSession s
        where s.clientWorkoutPlan.client.id = :clientId
          and s.status in ('ACTIVE','PAUSED')
        order by s.startedAt desc
        """)
    List<WorkoutExecutionSession> findActiveByClientId(@Param("clientId") String clientId);
}
