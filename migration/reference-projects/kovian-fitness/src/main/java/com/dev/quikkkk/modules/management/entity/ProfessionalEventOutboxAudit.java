package com.dev.quikkkk.modules.management.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
@Entity @Table(name="professional_event_outbox_audit")
public class ProfessionalEventOutboxAudit extends BaseEntity {
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="outbox_id",nullable=false) private ProfessionalEventOutbox outbox;
 @Column(nullable=false,length=40) private String action; @Column(name="from_status",length=30) private String fromStatus; @Column(name="to_status",length=30) private String toStatus;
 @Column(columnDefinition="TEXT") private String detail; @Column(length=120) private String actor;
 public ProfessionalEventOutboxAudit(){super();}
 public ProfessionalEventOutbox getOutbox(){return outbox;} public void setOutbox(ProfessionalEventOutbox v){outbox=v;} public String getAction(){return action;} public void setAction(String v){action=v;}
 public String getFromStatus(){return fromStatus;} public void setFromStatus(String v){fromStatus=v;} public String getToStatus(){return toStatus;} public void setToStatus(String v){toStatus=v;} public String getDetail(){return detail;} public void setDetail(String v){detail=v;} public String getActor(){return actor;} public void setActor(String v){actor=v;}
}