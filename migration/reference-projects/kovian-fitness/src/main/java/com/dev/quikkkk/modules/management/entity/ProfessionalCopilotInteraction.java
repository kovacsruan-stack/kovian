package com.dev.quikkkk.modules.management.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
@Entity @Table(name="professional_copilot_interactions",indexes=@Index(name="idx_copilot_client_date",columnList="client_id,created_date"))
public class ProfessionalCopilotInteraction extends BaseEntity {
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="client_id",nullable=false) private com.dev.quikkkk.modules.user.entity.ClientProfile client;
 @Column(name="requested_by",nullable=false,length=36) private String requestedBy;
 @Column(nullable=false,columnDefinition="TEXT") private String question;
 @Column(nullable=false,columnDefinition="TEXT") private String response;
 @Column(name="context_snapshot",nullable=false,columnDefinition="TEXT") private String contextSnapshot;
 @Column(nullable=false,length=30) private String mode;
 public ProfessionalCopilotInteraction(){super();}
 public com.dev.quikkkk.modules.user.entity.ClientProfile getClient(){return client;} public void setClient(com.dev.quikkkk.modules.user.entity.ClientProfile v){client=v;}
 public String getRequestedBy(){return requestedBy;} public void setRequestedBy(String v){requestedBy=v;} public String getQuestion(){return question;} public void setQuestion(String v){question=v;}
 public String getResponse(){return response;} public void setResponse(String v){response=v;} public String getContextSnapshot(){return contextSnapshot;} public void setContextSnapshot(String v){contextSnapshot=v;}
 public String getMode(){return mode;} public void setMode(String v){mode=v;}
}
