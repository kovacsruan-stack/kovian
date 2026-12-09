package com.dev.quikkkk.modules.management.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
@Entity @Table(name="professional_automation_rules")
public class ProfessionalAutomationRule extends BaseEntity {
 @Column(nullable=false,length=160) private String name; @Column(columnDefinition="TEXT") private String description;
 @Column(name="trigger_event",nullable=false,length=80) private String triggerEvent;
 @Enumerated(EnumType.STRING) @Column(name="action_type",nullable=false,length=80) private AutomationActionType actionType;
 @Column(nullable=false) private boolean active=true; @Column(name="cooldown_minutes",nullable=false) private int cooldownMinutes;
 @Column(name="action_title",length=200) private String actionTitle; @Column(name="action_message",columnDefinition="TEXT") private String actionMessage;
 @Enumerated(EnumType.STRING) @Column(name="action_priority",length=20) private FollowUpPriority actionPriority;
 @Column(name="action_due_minutes") private Integer actionDueMinutes;
 @Enumerated(EnumType.STRING) @Column(name="assigned_to_mode",nullable=false,length=30) private AutomationAssignedToMode assignedToMode=AutomationAssignedToMode.EVENT_ASSIGNEE; @Column(name="condition_code",length=80) private String conditionCode; @Column(name="condition_severity",length=20) private String conditionSeverity; @Column(name="quiet_hours_start") private java.time.LocalTime quietHoursStart; @Column(name="quiet_hours_end") private java.time.LocalTime quietHoursEnd;
 @Column(nullable=false) private int revision=1; @Column(name="max_executions_per_client_day",nullable=false) private int maxExecutionsPerClientDay=20; @Column(name="max_executions_per_assignee_day",nullable=false) private int maxExecutionsPerAssigneeDay=100; @Version @Column(nullable=false) private Long version;
 public ProfessionalAutomationRule(){super();}
 public String getName(){return name;} public void setName(String v){name=v;} public String getDescription(){return description;} public void setDescription(String v){description=v;}
 public String getTriggerEvent(){return triggerEvent;} public void setTriggerEvent(String v){triggerEvent=v;} public AutomationActionType getActionType(){return actionType;} public void setActionType(AutomationActionType v){actionType=v;}
 public boolean isActive(){return active;} public void setActive(boolean v){active=v;} public int getCooldownMinutes(){return cooldownMinutes;} public void setCooldownMinutes(int v){cooldownMinutes=v;}
 public String getActionTitle(){return actionTitle;} public void setActionTitle(String v){actionTitle=v;} public String getActionMessage(){return actionMessage;} public void setActionMessage(String v){actionMessage=v;}
 public FollowUpPriority getActionPriority(){return actionPriority;} public void setActionPriority(FollowUpPriority v){actionPriority=v;} public Integer getActionDueMinutes(){return actionDueMinutes;} public void setActionDueMinutes(Integer v){actionDueMinutes=v;}
 public AutomationAssignedToMode getAssignedToMode(){return assignedToMode;} public void setAssignedToMode(AutomationAssignedToMode v){assignedToMode=v;} public String getConditionCode(){return conditionCode;} public void setConditionCode(String v){conditionCode=v;} public String getConditionSeverity(){return conditionSeverity;} public void setConditionSeverity(String v){conditionSeverity=v;} public java.time.LocalTime getQuietHoursStart(){return quietHoursStart;} public void setQuietHoursStart(java.time.LocalTime v){quietHoursStart=v;} public java.time.LocalTime getQuietHoursEnd(){return quietHoursEnd;} public void setQuietHoursEnd(java.time.LocalTime v){quietHoursEnd=v;} public int getRevision(){return revision;} public void setRevision(int v){revision=v;} public int getMaxExecutionsPerClientDay(){return maxExecutionsPerClientDay;} public void setMaxExecutionsPerClientDay(int v){maxExecutionsPerClientDay=v;} public int getMaxExecutionsPerAssigneeDay(){return maxExecutionsPerAssigneeDay;} public void setMaxExecutionsPerAssigneeDay(int v){maxExecutionsPerAssigneeDay=v;} public Long getVersion(){return version;} public void setVersion(Long v){version=v;}
}