package com.dev.quikkkk.modules.management.repository;
import jakarta.persistence.LockModeType;

import com.dev.quikkkk.modules.management.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.*;

public interface IProfessionalFollowUpRepository extends JpaRepository<ProfessionalFollowUp, String> {
    Optional<ProfessionalFollowUp> findByIdempotencyKey(String key);

    @Query("SELECT f FROM ProfessionalFollowUp f WHERE f.client.id = :clientId ORDER BY CASE f.status WHEN com.dev.quikkkk.modules.management.entity.FollowUpStatus.OPEN THEN 0 WHEN com.dev.quikkkk.modules.management.entity.FollowUpStatus.IN_PROGRESS THEN 1 ELSE 2 END, f.dueDate ASC NULLS LAST, f.createdDate DESC")
    Page<ProfessionalFollowUp> findByClientId(@Param("clientId") String clientId, Pageable pageable);

    @Query("SELECT f FROM ProfessionalFollowUp f WHERE f.status IN (com.dev.quikkkk.modules.management.entity.FollowUpStatus.OPEN, com.dev.quikkkk.modules.management.entity.FollowUpStatus.IN_PROGRESS) AND f.dueDate IS NOT NULL AND f.dueDate <= :now ORDER BY f.dueDate ASC")
    List<ProfessionalFollowUp> findDue(@Param("now") LocalDateTime now, Pageable pageable);

    @Query("SELECT f FROM ProfessionalFollowUp f WHERE f.status IN (com.dev.quikkkk.modules.management.entity.FollowUpStatus.OPEN, com.dev.quikkkk.modules.management.entity.FollowUpStatus.IN_PROGRESS) AND f.dueDate IS NOT NULL AND f.dueDate <= :now AND f.assignedTo IS NOT NULL AND f.assignedTo <> '' AND (f.lastDueNotificationDate IS NULL OR f.lastDueNotificationDate < :today) ORDER BY f.dueDate ASC")
    List<ProfessionalFollowUp> findDueForNotification(@Param("now") LocalDateTime now, @Param("today") java.time.LocalDate today, Pageable pageable);

    @Query("SELECT COUNT(f) FROM ProfessionalFollowUp f WHERE f.assignedTo = :assignedTo AND f.status IN (com.dev.quikkkk.modules.management.entity.FollowUpStatus.OPEN, com.dev.quikkkk.modules.management.entity.FollowUpStatus.IN_PROGRESS)")
    long countOpenByAssignedTo(@Param("assignedTo") String assignedTo);

    @Query("SELECT COUNT(f) FROM ProfessionalFollowUp f WHERE f.assignedTo = :assignedTo AND f.status IN (com.dev.quikkkk.modules.management.entity.FollowUpStatus.OPEN, com.dev.quikkkk.modules.management.entity.FollowUpStatus.IN_PROGRESS) AND f.dueDate IS NOT NULL AND f.dueDate <= :now")
    long countDueByAssignedTo(@Param("assignedTo") String assignedTo, @Param("now") LocalDateTime now);


    @Query("SELECT f FROM ProfessionalFollowUp f WHERE f.assignedTo = :assignedTo AND (:status IS NULL OR f.status = :status) AND (:priority IS NULL OR f.priority = :priority) AND (:search IS NULL OR LOWER(f.title) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(f.description) LIKE LOWER(CONCAT('%', :search, '%'))) ORDER BY CASE f.priority WHEN com.dev.quikkkk.modules.management.entity.FollowUpPriority.URGENT THEN 0 WHEN com.dev.quikkkk.modules.management.entity.FollowUpPriority.HIGH THEN 1 WHEN com.dev.quikkkk.modules.management.entity.FollowUpPriority.MEDIUM THEN 2 ELSE 3 END, f.dueDate ASC NULLS LAST, f.createdDate DESC")
    Page<ProfessionalFollowUp> findCommandCenter(@Param("assignedTo") String assignedTo, @Param("status") FollowUpStatus status, @Param("priority") FollowUpPriority priority, @Param("search") String search, Pageable pageable);


    @Query("SELECT COUNT(f) FROM ProfessionalFollowUp f WHERE f.assignedTo = :assignedTo AND f.status = com.dev.quikkkk.modules.management.entity.FollowUpStatus.COMPLETED AND f.completedDate >= :from")
    long countCompletedSince(@Param("assignedTo") String assignedTo, @Param("from") LocalDateTime from);

    @Query("SELECT COUNT(f) FROM ProfessionalFollowUp f WHERE f.assignedTo = :assignedTo AND f.status IN (com.dev.quikkkk.modules.management.entity.FollowUpStatus.OPEN, com.dev.quikkkk.modules.management.entity.FollowUpStatus.IN_PROGRESS) AND f.dueDate IS NOT NULL AND f.dueDate >= :from AND f.dueDate < :to")
    long countDueBetween(@Param("assignedTo") String assignedTo, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM ProfessionalFollowUp f WHERE f.id = :id")
    Optional<ProfessionalFollowUp> findByIdForUpdate(@Param("id") String id);
}
