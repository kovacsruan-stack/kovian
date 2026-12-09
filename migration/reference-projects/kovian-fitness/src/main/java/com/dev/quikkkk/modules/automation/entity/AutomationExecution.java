package com.dev.quikkkk.modules.automation.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
import java.time.LocalDate;
@Entity @Table(name="automation_executions",uniqueConstraints=@UniqueConstraint(name="uq_automation_execution",columnNames={"rule_id","client_id","execution_date"}))
public class AutomationExecution extends BaseEntity{
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="rule_id",nullable=false) private AutomationRule rule;
 @Column(name="client_id",nullable=false,length=36) private String clientId;
 @Column(name="execution_date",nullable=false) private LocalDate executionDate;
 public AutomationRule getRule(){return rule;} public void setRule(AutomationRule v){rule=v;} public String getClientId(){return clientId;} public void setClientId(String v){clientId=v;} public LocalDate getExecutionDate(){return executionDate;} public void setExecutionDate(LocalDate v){executionDate=v;}
}