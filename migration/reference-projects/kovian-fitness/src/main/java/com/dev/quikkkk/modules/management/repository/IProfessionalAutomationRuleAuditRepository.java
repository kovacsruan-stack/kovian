package com.dev.quikkkk.modules.management.repository;
import com.dev.quikkkk.modules.management.entity.ProfessionalAutomationRuleAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface IProfessionalAutomationRuleAuditRepository extends JpaRepository<ProfessionalAutomationRuleAudit,String>{
 List<ProfessionalAutomationRuleAudit> findByRuleIdOrderByCreatedDateDesc(String ruleId);
}