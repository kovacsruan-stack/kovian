package com.dev.quikkkk.modules.management.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
@Entity @Table(name="professional_follow_up_audit",indexes=@Index(name="idx_followup_audit_followup",columnList="follow_up_id,created_date"))
public class ProfessionalFollowUpAudit extends BaseEntity {
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="follow_up_id",nullable=false) private ProfessionalFollowUp followUp;
 @Column(nullable=false,length=40) private String action;
 @Column(name="from_status",length=30) private String fromStatus;
 @Column(name="to_status",length=30) private String toStatus;
 @Column(columnDefinition="TEXT") private String detail;
 public ProfessionalFollowUpAudit(){super();}
 public ProfessionalFollowUp getFollowUp(){return followUp;} public void setFollowUp(ProfessionalFollowUp v){followUp=v;}
 public String getAction(){return action;} public void setAction(String v){action=v;}
 public String getFromStatus(){return fromStatus;} public void setFromStatus(String v){fromStatus=v;}
 public String getToStatus(){return toStatus;} public void setToStatus(String v){toStatus=v;}
 public String getDetail(){return detail;} public void setDetail(String v){detail=v;}
}
