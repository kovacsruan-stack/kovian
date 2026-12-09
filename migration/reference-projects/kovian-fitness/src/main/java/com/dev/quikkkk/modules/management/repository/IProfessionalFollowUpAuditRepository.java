package com.dev.quikkkk.modules.management.repository;
import com.dev.quikkkk.modules.management.entity.ProfessionalFollowUpAudit;
import org.springframework.data.domain.*;
public interface IProfessionalFollowUpAuditRepository extends org.springframework.data.jpa.repository.JpaRepository<ProfessionalFollowUpAudit,String>{
 Page<ProfessionalFollowUpAudit> findByFollowUpIdAndFollowUpClientIdOrderByCreatedDateDesc(String followUpId, String clientId, Pageable pageable);
}
