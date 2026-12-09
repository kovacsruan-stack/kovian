package com.dev.quikkkk.modules.management.repository;
import com.dev.quikkkk.modules.management.entity.ProfessionalEventOutboxAudit;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
public interface IProfessionalEventOutboxAuditRepository extends JpaRepository<ProfessionalEventOutboxAudit,String>{Page<ProfessionalEventOutboxAudit> findByOutboxIdOrderByCreatedDateDesc(String outboxId,Pageable pageable);
 @Modifying @Query("delete from ProfessionalEventOutboxAudit a where a.outbox.id in (select e.id from ProfessionalEventOutbox e where e.status = com.dev.quikkkk.modules.management.entity.ProfessionalEventOutboxStatus.PROCESSED and e.processedAt < :cutoff)") int deleteForProcessedBefore(@Param("cutoff") LocalDateTime cutoff);}