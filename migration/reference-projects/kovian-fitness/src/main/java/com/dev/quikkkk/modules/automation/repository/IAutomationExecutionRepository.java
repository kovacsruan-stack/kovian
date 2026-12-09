package com.dev.quikkkk.modules.automation.repository;
import com.dev.quikkkk.modules.automation.entity.AutomationExecution;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
public interface IAutomationExecutionRepository extends JpaRepository<AutomationExecution,String>{boolean existsByRuleIdAndClientIdAndExecutionDate(String ruleId,String clientId,LocalDate date);}