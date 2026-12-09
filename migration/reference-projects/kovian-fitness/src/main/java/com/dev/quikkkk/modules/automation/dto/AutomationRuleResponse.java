package com.dev.quikkkk.modules.automation.dto;
public record AutomationRuleResponse(String id,String triggerType,String name,String messageTemplate,Integer thresholdDays,boolean enabled){}