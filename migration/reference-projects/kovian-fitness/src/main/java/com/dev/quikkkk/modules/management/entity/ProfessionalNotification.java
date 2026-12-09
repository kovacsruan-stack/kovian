package com.dev.quikkkk.modules.management.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="professional_notifications", indexes=@Index(name="idx_prof_notification_recipient",columnList="recipient_user_id,read_at,created_date"))
public class ProfessionalNotification extends BaseEntity {
 @Column(name="recipient_user_id",nullable=false,length=36) private String recipientUserId;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="client_id") private com.dev.quikkkk.modules.user.entity.ClientProfile client;
 @Column(nullable=false,length=60) private String type;
 @Column(nullable=false,length=200) private String title;
 @Column(nullable=false,columnDefinition="TEXT") private String message;
 @Column(name="reference_id",length=36) private String referenceId;
 @Column(name="idempotency_key",nullable=false,unique=true,length=180) private String idempotencyKey;
 @Column(name="read_at") private LocalDateTime readAt;
 public ProfessionalNotification(){super();}
 public String getRecipientUserId(){return recipientUserId;} public void setRecipientUserId(String v){recipientUserId=v;}
 public com.dev.quikkkk.modules.user.entity.ClientProfile getClient(){return client;} public void setClient(com.dev.quikkkk.modules.user.entity.ClientProfile v){client=v;}
 public String getType(){return type;} public void setType(String v){type=v;} public String getTitle(){return title;} public void setTitle(String v){title=v;}
 public String getMessage(){return message;} public void setMessage(String v){message=v;} public String getReferenceId(){return referenceId;} public void setReferenceId(String v){referenceId=v;}
 public String getIdempotencyKey(){return idempotencyKey;} public void setIdempotencyKey(String v){idempotencyKey=v;} public LocalDateTime getReadAt(){return readAt;} public void setReadAt(LocalDateTime v){readAt=v;}
}
