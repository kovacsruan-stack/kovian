package com.dev.quikkkk.modules.management.repository;
import com.dev.quikkkk.modules.management.entity.ProfessionalAutomationExecution;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.*;
public interface IProfessionalAutomationExecutionRepository extends JpaRepository<ProfessionalAutomationExecution,String>{
 Optional<ProfessionalAutomationExecution> findByIdempotencyKey(String key);
 @Query("select e from ProfessionalAutomationExecution e where e.rule.id=:ruleId and e.client.id=:clientId and e.createdDate>=:since order by e.createdDate desc")
 List<ProfessionalAutomationExecution> findRecentForClient(@Param("ruleId") String ruleId,@Param("clientId") String clientId,@Param("since") LocalDateTime since,Pageable pageable);
 Page<ProfessionalAutomationExecution> findByClientIdOrderByCreatedDateDesc(String clientId,Pageable pageable);
 Page<ProfessionalAutomationExecution> findByRuleIdOrderByCreatedDateDesc(String ruleId,Pageable pageable);
 long countByRuleIdAndClientIdAndCreatedDateGreaterThanEqual(String ruleId,String clientId,LocalDateTime since);
 long countByAssignedToAndCreatedDateGreaterThanEqual(String assignedTo,LocalDateTime since);
 long countByStatusAndCreatedDateGreaterThanEqual(com.dev.quikkkk.modules.management.entity.AutomationExecutionStatus status,LocalDateTime since);
 long countByCreatedDateGreaterThanEqual(LocalDateTime since);
}