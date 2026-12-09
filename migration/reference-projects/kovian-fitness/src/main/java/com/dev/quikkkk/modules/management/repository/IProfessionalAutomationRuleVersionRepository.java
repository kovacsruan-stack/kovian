package com.dev.quikkkk.modules.management.repository;
import com.dev.quikkkk.modules.management.entity.ProfessionalAutomationRuleVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface IProfessionalAutomationRuleVersionRepository extends JpaRepository<ProfessionalAutomationRuleVersion,String>{
 Optional<ProfessionalAutomationRuleVersion> findTopByRuleIdOrderByVersionNumberDesc(String ruleId);
 List<ProfessionalAutomationRuleVersion> findByRuleIdOrderByVersionNumberDesc(String ruleId);
 Optional<ProfessionalAutomationRuleVersion> findByRuleIdAndVersionNumber(String ruleId,int versionNumber);
}