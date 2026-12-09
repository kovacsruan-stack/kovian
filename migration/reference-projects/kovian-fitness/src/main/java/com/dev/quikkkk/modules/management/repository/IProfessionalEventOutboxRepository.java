package com.dev.quikkkk.modules.management.repository;
import jakarta.persistence.LockModeType;
import com.dev.quikkkk.modules.management.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.*;
public interface IProfessionalEventOutboxRepository extends JpaRepository<ProfessionalEventOutbox,String>{
 Optional<ProfessionalEventOutbox> findByIdempotencyKey(String key);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select e from ProfessionalEventOutbox e where e.status IN (com.dev.quikkkk.modules.management.entity.ProfessionalEventOutboxStatus.PENDING, com.dev.quikkkk.modules.management.entity.ProfessionalEventOutboxStatus.FAILED) and e.availableAt <= :now order by e.createdDate asc")
 List<ProfessionalEventOutbox> claimable(@Param("now") LocalDateTime now,Pageable pageable);
 @Query("select e from ProfessionalEventOutbox e where e.status = com.dev.quikkkk.modules.management.entity.ProfessionalEventOutboxStatus.PROCESSING and e.lockedAt < :cutoff")
 List<ProfessionalEventOutbox> staleProcessing(@Param("cutoff") LocalDateTime cutoff,Pageable pageable);
 Page<ProfessionalEventOutbox> findByStatusOrderByCreatedDateAsc(ProfessionalEventOutboxStatus status,Pageable pageable);
 @Query("select count(e) from ProfessionalEventOutbox e where e.status in (com.dev.quikkkk.modules.management.entity.ProfessionalEventOutboxStatus.PENDING, com.dev.quikkkk.modules.management.entity.ProfessionalEventOutboxStatus.FAILED) and e.availableAt <= :now")
 long countReady(@Param("now") LocalDateTime now);
 @Modifying @Query("delete from ProfessionalEventOutbox e where e.status = com.dev.quikkkk.modules.management.entity.ProfessionalEventOutboxStatus.PROCESSED and e.processedAt < :cutoff")
 int deleteProcessedBefore(@Param("cutoff") LocalDateTime cutoff);
 @Query("select count(e) from ProfessionalEventOutbox e where e.status=:status") long countByStatus(@Param("status") ProfessionalEventOutboxStatus status);
}