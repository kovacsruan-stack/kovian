package com.dev.quikkkk.modules.management.repository;
import com.dev.quikkkk.modules.management.entity.ProfessionalAutomationRuleExperiment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface IProfessionalAutomationRuleExperimentRepository extends JpaRepository<ProfessionalAutomationRuleExperiment,String>{
 List<ProfessionalAutomationRuleExperiment> findByRuleIdOrderByCreatedDateDesc(String ruleId);
 List<ProfessionalAutomationRuleExperiment> findByStatusOrderByCreatedDateDesc(String status);
}