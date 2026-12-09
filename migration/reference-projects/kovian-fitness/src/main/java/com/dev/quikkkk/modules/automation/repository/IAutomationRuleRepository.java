package com.dev.quikkkk.modules.automation.repository;
import com.dev.quikkkk.modules.automation.entity.AutomationRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface IAutomationRuleRepository extends JpaRepository<AutomationRule,String>{List<AutomationRule> findAllByOwnerUserIdAndEnabledTrue(String ownerUserId);
 List<AutomationRule> findAllByEnabledTrue();}