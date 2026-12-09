package com.dev.quikkkk.modules.automation.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
@Entity @Table(name="automation_rules",indexes=@Index(name="idx_automation_rule_owner_enabled",columnList="owner_user_id,enabled"))
public class AutomationRule extends BaseEntity{
 @Column(name="owner_user_id",nullable=false,length=36) private String ownerUserId;
 @Column(nullable=false,length=40) private String triggerType;
 @Column(nullable=false,length=160) private String name;
 @Column(nullable=false,columnDefinition="TEXT") private String messageTemplate;
 @Column(name="threshold_days") private Integer thresholdDays;
 @Column(nullable=false) private boolean enabled=true;
 public String getOwnerUserId(){return ownerUserId;} public void setOwnerUserId(String v){ownerUserId=v;} public String getTriggerType(){return triggerType;} public void setTriggerType(String v){triggerType=v;} public String getName(){return name;} public void setName(String v){name=v;} public String getMessageTemplate(){return messageTemplate;} public void setMessageTemplate(String v){messageTemplate=v;} public Integer getThresholdDays(){return thresholdDays;} public void setThresholdDays(Integer v){thresholdDays=v;} public boolean isEnabled(){return enabled;} public void setEnabled(boolean v){enabled=v;}
}