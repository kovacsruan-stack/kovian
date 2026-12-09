package com.dev.quikkkk.modules.management.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="professional_automation_executions")
public class ProfessionalAutomationExecution extends BaseEntity {
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="rule_id",nullable=false) private ProfessionalAutomationRule rule;
 @Column(name="event_type",nullable=false,length=80) private String eventType; @Column(name="event_reference_id",nullable=false,length=120) private String eventReferenceId; @Column(name="assigned_to",length=120) private String assignedTo;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="client_id") private com.dev.quikkkk.modules.user.entity.ClientProfile client;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private AutomationExecutionStatus status;
 @Column(name="idempotency_key",nullable=false,unique=true,length=220) private String idempotencyKey;
 @Column(name="executed_date") private LocalDateTime executedDate; @Column(name="failure_message",columnDefinition="TEXT") private String failureMessage;
 @Version @Column(nullable=false) private Long version;
 public ProfessionalAutomationExecution(){super();}
 public ProfessionalAutomationRule getRule(){return rule;} public void setRule(ProfessionalAutomationRule v){rule=v;} public String getEventType(){return eventType;} public void setEventType(String v){eventType=v;}
 public String getEventReferenceId(){return eventReferenceId;} public void setEventReferenceId(String v){eventReferenceId=v;} public String getAssignedTo(){return assignedTo;} public void setAssignedTo(String v){assignedTo=v;} public com.dev.quikkkk.modules.user.entity.ClientProfile getClient(){return client;} public void setClient(com.dev.quikkkk.modules.user.entity.ClientProfile v){client=v;}
 public AutomationExecutionStatus getStatus(){return status;} public void setStatus(AutomationExecutionStatus v){status=v;} public String getIdempotencyKey(){return idempotencyKey;} public void setIdempotencyKey(String v){idempotencyKey=v;}
 public LocalDateTime getExecutedDate(){return executedDate;} public void setExecutedDate(LocalDateTime v){executedDate=v;} public String getFailureMessage(){return failureMessage;} public void setFailureMessage(String v){failureMessage=v;}
 public Long getVersion(){return version;} public void setVersion(Long v){version=v;}
}