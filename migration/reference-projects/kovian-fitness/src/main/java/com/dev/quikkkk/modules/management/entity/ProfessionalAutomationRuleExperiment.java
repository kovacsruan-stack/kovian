package com.dev.quikkkk.modules.management.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="professional_automation_rule_experiments")
public class ProfessionalAutomationRuleExperiment extends BaseEntity {
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="rule_id",nullable=false) private ProfessionalAutomationRule rule;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="version_id",nullable=false) private ProfessionalAutomationRuleVersion version;
 @Column(nullable=false,length=160) private String name;
 @Column(nullable=false,length=20) private String mode;
 @Column(nullable=false,length=20) private String status;
 @Column(name="allocation_percent",nullable=false) private int allocationPercent;
 @Column(name="safety_gate",length=120) private String safetyGate;
 @Column(name="success_metric",length=160) private String successMetric;
 @Column(name="results_summary",columnDefinition="TEXT") private String resultsSummary;
 @Column(name="start_date") private LocalDateTime startDate;
 @Column(name="end_date") private LocalDateTime endDate;
 public ProfessionalAutomationRuleExperiment(){super();}
 public ProfessionalAutomationRule getRule(){return rule;} public void setRule(ProfessionalAutomationRule v){rule=v;}
 public ProfessionalAutomationRuleVersion getVersion(){return version;} public void setVersion(ProfessionalAutomationRuleVersion v){version=v;}
 public String getName(){return name;} public void setName(String v){name=v;}
 public String getMode(){return mode;} public void setMode(String v){mode=v;}
 public String getStatus(){return status;} public void setStatus(String v){status=v;}
 public int getAllocationPercent(){return allocationPercent;} public void setAllocationPercent(int v){allocationPercent=v;}
 public String getSafetyGate(){return safetyGate;} public void setSafetyGate(String v){safetyGate=v;}
 public String getSuccessMetric(){return successMetric;} public void setSuccessMetric(String v){successMetric=v;}
 public String getResultsSummary(){return resultsSummary;} public void setResultsSummary(String v){resultsSummary=v;}
 public LocalDateTime getStartDate(){return startDate;} public void setStartDate(LocalDateTime v){startDate=v;}
 public LocalDateTime getEndDate(){return endDate;} public void setEndDate(LocalDateTime v){endDate=v;}
}