package com.dev.quikkkk.modules.management.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="professional_automation_rule_versions")
public class ProfessionalAutomationRuleVersion extends BaseEntity {
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="rule_id",nullable=false) private ProfessionalAutomationRule rule;
 @Column(name="version_number",nullable=false) private int versionNumber;
 @Column(nullable=false,length=30) private String status;
 @Column(name="snapshot_json",nullable=false,columnDefinition="TEXT") private String snapshotJson;
 @Column(name="change_note",columnDefinition="TEXT") private String changeNote;
 @Column(name="approved_date") private LocalDateTime approvedDate;
 @Column(name="approved_by",length=255) private String approvedBy;
 @Column(name="published_date") private LocalDateTime publishedDate;
 @Column(name="published_by",length=255) private String publishedBy;
 public ProfessionalAutomationRuleVersion(){super();}
 public ProfessionalAutomationRule getRule(){return rule;} public void setRule(ProfessionalAutomationRule v){rule=v;}
 public int getVersionNumber(){return versionNumber;} public void setVersionNumber(int v){versionNumber=v;}
 public String getStatus(){return status;} public void setStatus(String v){status=v;}
 public String getSnapshotJson(){return snapshotJson;} public void setSnapshotJson(String v){snapshotJson=v;}
 public String getChangeNote(){return changeNote;} public void setChangeNote(String v){changeNote=v;}
 public LocalDateTime getApprovedDate(){return approvedDate;} public void setApprovedDate(LocalDateTime v){approvedDate=v;}
 public String getApprovedBy(){return approvedBy;} public void setApprovedBy(String v){approvedBy=v;}
 public LocalDateTime getPublishedDate(){return publishedDate;} public void setPublishedDate(LocalDateTime v){publishedDate=v;}
 public String getPublishedBy(){return publishedBy;} public void setPublishedBy(String v){publishedBy=v;}
}