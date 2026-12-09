package com.dev.quikkkk.modules.management.repository;
import com.dev.quikkkk.modules.management.entity.ProfessionalCopilotInteraction;
import org.springframework.data.domain.*;
public interface IProfessionalCopilotInteractionRepository extends org.springframework.data.jpa.repository.JpaRepository<ProfessionalCopilotInteraction,String>{
 Page<ProfessionalCopilotInteraction> findByClientIdOrderByCreatedDateDesc(String clientId,Pageable pageable);
}
