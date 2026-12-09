package com.dev.quikkkk.modules.management.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
@Entity @Table(name="professional_automation_rule_audit")
public class ProfessionalAutomationRuleAudit extends BaseEntity {
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="rule_id",nullable=false) private ProfessionalAutomationRule rule;
 @Column(nullable=false,length=40) private String action;
 @Column(name="from_active") private Boolean fromActive;
 @Column(name="to_active") private Boolean toActive;
 @Column(nullable=false) private int revision;
 @Column(columnDefinition="TEXT") private String detail;
 public ProfessionalAutomationRuleAudit(){super();}
 public ProfessionalAutomationRule getRule(){return rule;} public void setRule(ProfessionalAutomationRule v){rule=v;}
 public String getAction(){return action;} public void setAction(String v){action=v;}
 public Boolean getFromActive(){return fromActive;} public void setFromActive(Boolean v){fromActive=v;}
 public Boolean getToActive(){return toActive;} public void setToActive(Boolean v){toActive=v;}
 public int getRevision(){return revision;} public void setRevision(int v){revision=v;}
 public String getDetail(){return detail;} public void setDetail(String v){detail=v;}
}