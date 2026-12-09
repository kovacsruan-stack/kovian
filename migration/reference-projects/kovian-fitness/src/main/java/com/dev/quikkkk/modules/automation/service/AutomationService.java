package com.dev.quikkkk.modules.automation.service;
import com.dev.quikkkk.modules.automation.dto.*; import java.util.*;
public interface AutomationService{List<AutomationRuleResponse> list();AutomationRuleResponse create(AutomationRuleRequest r);AutomationRuleResponse update(String id,AutomationRuleRequest r);void runDueRules();}