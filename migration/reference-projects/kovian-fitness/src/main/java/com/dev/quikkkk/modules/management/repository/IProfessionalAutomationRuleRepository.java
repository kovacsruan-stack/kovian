package com.dev.quikkkk.modules.management.repository;
import com.dev.quikkkk.modules.management.entity.ProfessionalAutomationRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface IProfessionalAutomationRuleRepository extends JpaRepository<ProfessionalAutomationRule,String>{ List<ProfessionalAutomationRule> findByTriggerEventAndActiveTrueOrderByCreatedDateAsc(String triggerEvent); }