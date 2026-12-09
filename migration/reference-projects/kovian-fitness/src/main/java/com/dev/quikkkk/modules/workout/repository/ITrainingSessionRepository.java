package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.TrainingSession;
import com.dev.quikkkk.modules.workout.enums.TrainingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ITrainingSessionRepository extends JpaRepository<TrainingSession, String> {
    @Query("""
            SELECT DISTINCT s FROM TrainingSession s
            JOIN s.trainer t
            LEFT JOIN t.specialization spec
            WHERE :search IS NULL OR :search = ''
            OR LOWER(CAST(s.type AS string)) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(t.firstname) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(t.lastname) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(spec.name) LIKE LOWER(CONCAT('%', :search, '%'))
            """)
    Page<TrainingSession> findAllWithOptionalSearch(@Param("search") String search, Pageable pageable);

    @Query("""
            SELECT DISTINCT s FROM TrainingSession s
            JOIN s.trainer t
            LEFT JOIN t.specialization spec
            WHERE s.trainer.id = :trainerId
            AND (:search IS NULL OR :search = ''
            OR LOWER(CAST(s.type AS string)) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(t.firstname) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(t.lastname) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(spec.name) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<TrainingSession> findAllByTrainerWithOptionalSearch(@Param("trainerId") String trainerId, @Param("search") String search, Pageable pageable);

    @Query("""
            SELECT DISTINCT s FROM TrainingSession s
            JOIN s.trainer t
            LEFT JOIN t.specialization spec
            WHERE s.status = 'SCHEDULED'
            AND (:search IS NULL OR :search = ''
            OR LOWER(CAST(s.type AS string)) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(t.firstname) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(t.lastname) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(spec.name) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<TrainingSession> findScheduledWithOptionalSearch(@Param("search") String search, Pageable pageable);

    @Query("SELECT COUNT(c) > 0 FROM TrainingSession s JOIN s.clients c WHERE s.id = :sessionId AND c.id = :clientId")
    boolean existsClientInSession(String sessionId, String clientId);

    @Query("SELECT COUNT(s) FROM TrainingSession s WHERE s.trainer.id = :trainerId")
    long countAllSessionsByTrainer(@Param("trainerId") String trainerId);

    @Query("""
            SELECT COUNT(s)
            FROM TrainingSession s
            WHERE s.trainer.id = :trainerId
              AND s.status = 'COMPLETED'
              AND s.endTime <= CURRENT_TIMESTAMP
            """)
    long countCompletedSessionsByTrainer(@Param("trainerId") String trainerId);

    @Query("""
            SELECT COUNT(c)
            FROM TrainingSession s
            JOIN s.clients c
            WHERE s.trainer.id = :trainerId
              AND s.status = 'COMPLETED'
              AND s.endTime <= CURRENT_TIMESTAMP
            """)
    long countCompletedBookingsByTrainer(@Param("trainerId") String trainerId);

    @Query("SELECT COUNT(s) > 0 FROM TrainingSession s JOIN s.trainer t JOIN s.clients c WHERE t.user.id = :trainerUserId AND c.id = :clientId")
    boolean existsSessionWithTrainerUserAndClient(@Param("trainerUserId") String trainerUserId, @Param("clientId") String clientId);

    @Query("SELECT MAX(s.startTime) FROM TrainingSession s JOIN s.clients c WHERE c.id = :clientId AND s.status = 'COMPLETED'")
    LocalDateTime findLastCompletedSessionByClient(@Param("clientId") String clientId);

    @Query("""
            SELECT COUNT(s)
            FROM TrainingSession s
            JOIN s.clients c
            WHERE c.id = :clientId
              AND s.startTime < CURRENT_TIMESTAMP
              AND s.status IN ('SCHEDULED', 'COMPLETED')
            """)
    long countPlannedSessionsByClient(@Param("clientId") String clientId);

    @Query("SELECT COUNT(s) FROM TrainingSession s JOIN s.clients c WHERE c.id = :clientId AND s.status = 'COMPLETED' AND s.endTime < CURRENT_TIMESTAMP")
    long countCompletedSessionsByClient(@Param("clientId") String clientId);

    @Query("SELECT COUNT(s) FROM TrainingSession s JOIN s.clients c WHERE c.id = :clientId AND s.startTime > CURRENT_TIMESTAMP AND s.status = 'SCHEDULED'")
    long countFutureScheduledSessionsByClient(@Param("clientId") String clientId);

    @Query("SELECT MIN(s.startTime) FROM TrainingSession s JOIN s.clients c WHERE c.id = :clientId AND s.startTime > CURRENT_TIMESTAMP AND s.status = 'SCHEDULED'")
    LocalDateTime findNextScheduledSessionByClient(@Param("clientId") String clientId);

    @Query("""
            SELECT COUNT(ts) > 0 FROM TrainingSession ts
            WHERE ts.trainer.id = :trainerId AND ts.status = 'SCHEDULED'
            AND ts.startTime < :endTime AND ts.endTime > :startTime
            """)
    boolean hasOverlappingSession(@Param("trainerId") String trainerId, @Param("startTime") LocalDateTime startTime,
                                  @Param("endTime") LocalDateTime endTime);
     @Query("""
             SELECT COUNT(ts) > 0 FROM TrainingSession ts WHERE ts.trainer.id = :trainerId AND ts.id <> :sessionId AND ts.status = 'SCHEDULED' AND ts.startTime < :endTime AND ts.endTime > :startTime
             """)
    boolean hasOverlappingSessionExcluding(@Param("trainerId") String trainerId, @Param("sessionId") String sessionId, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("FROM TrainingSession ts WHERE ts.id = :id")
    Optional<TrainingSession> findByIdWithPessimisticLock(@Param("id") String id);

    List<TrainingSession> findAllByTrainerIdAndStatusAndStartTimeAfter(String id, TrainingStatus trainingStatus, LocalDateTime now);

    @Query("SELECT COUNT(ts) FROM TrainingSession ts JOIN ts.clients c WHERE c.id = :clientId AND ts.startTime > :now AND ts.status = 'SCHEDULED'")
    long countFutureBookings(@Param("clientId") String clientId, @Param("now") LocalDateTime now);

    @Query("SELECT COUNT(ts) > 0 FROM TrainingSession ts JOIN ts.clients c WHERE ts.trainer.id = :trainerId AND c.id = :clientId AND ts.status = 'COMPLETED'")
    boolean existsCompletedSessionWithTrainer(@Param("trainerId") String trainerId, @Param("clientId") String clientId);

    boolean existsByTrainingClassIdAndStartTime(String trainingClassId, LocalDateTime startTime);
    @Query("SELECT s FROM TrainingSession s WHERE s.trainer.id = :trainerId AND s.status = 'SCHEDULED' AND s.startTime < :endTime AND s.endTime > :startTime ORDER BY s.startTime ASC")
    List<TrainingSession> findTrainerAvailability(@Param("trainerId") String trainerId, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    List<TrainingSession> findAllByTrainingClassIdAndStartTimeBetweenOrderByStartTimeAsc(String trainingClassId, LocalDateTime startInclusive, LocalDateTime endInclusive);

    @Query("SELECT s FROM TrainingSession s JOIN s.clients c WHERE c.id = :clientId AND s.startTime BETWEEN :startInclusive AND :endInclusive ORDER BY s.startTime ASC")
    List<TrainingSession> findCalendarSessionsForClient(@Param("clientId") String clientId, @Param("startInclusive") LocalDateTime startInclusive, @Param("endInclusive") LocalDateTime endInclusive);

    @Query("SELECT s FROM TrainingSession s WHERE s.trainer.id = :trainerId AND s.startTime BETWEEN :startInclusive AND :endInclusive ORDER BY s.startTime ASC")
    List<TrainingSession> findCalendarSessionsForTrainer(@Param("trainerId") String trainerId, @Param("startInclusive") LocalDateTime startInclusive, @Param("endInclusive") LocalDateTime endInclusive);

    @Query("SELECT s FROM TrainingSession s WHERE s.startTime BETWEEN :startInclusive AND :endInclusive ORDER BY s.startTime ASC")
    List<TrainingSession> findCalendarSessionsForAdmin(@Param("startInclusive") LocalDateTime startInclusive, @Param("endInclusive") LocalDateTime endInclusive);
}
