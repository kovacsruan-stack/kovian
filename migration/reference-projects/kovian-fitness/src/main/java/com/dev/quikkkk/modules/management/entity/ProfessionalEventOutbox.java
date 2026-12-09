package com.dev.quikkkk.modules.management.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="professional_event_outbox")
public class ProfessionalEventOutbox extends BaseEntity {
 @Column(name="event_type",nullable=false,length=80) private String eventType;
 @Column(name="reference_id",nullable=false,length=120) private String referenceId;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="client_id") private com.dev.quikkkk.modules.user.entity.ClientProfile client;
 @Column(length=36) private String assignee; @Column(length=36) private String actor; @Column(name="source_code",length=80) private String sourceCode; @Column(name="correlation_id",length=120) private String correlationId;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) private ProfessionalEventOutboxStatus status=ProfessionalEventOutboxStatus.PENDING;
 @Column(nullable=false) private int attempts; @Column(name="available_at",nullable=false) private LocalDateTime availableAt; @Column(name="locked_at") private LocalDateTime lockedAt; @Column(name="worker_id",length=120) private String workerId;
 @Column(name="processed_at") private LocalDateTime processedAt; @Column(name="last_error",columnDefinition="TEXT") private String lastError;
 @Column(name="idempotency_key",nullable=false,unique=true,length=220) private String idempotencyKey;
 @Version @Column(nullable=false) private Long version;
 public ProfessionalEventOutbox(){super();}
 public String getEventType(){return eventType;} public void setEventType(String v){eventType=v;} public String getReferenceId(){return referenceId;} public void setReferenceId(String v){referenceId=v;}
 public com.dev.quikkkk.modules.user.entity.ClientProfile getClient(){return client;} public void setClient(com.dev.quikkkk.modules.user.entity.ClientProfile v){client=v;}
 public String getAssignee(){return assignee;} public void setAssignee(String v){assignee=v;} public String getActor(){return actor;} public void setActor(String v){actor=v;} public String getSourceCode(){return sourceCode;} public void setSourceCode(String v){sourceCode=v;} public String getCorrelationId(){return correlationId;} public void setCorrelationId(String v){correlationId=v;}
 public ProfessionalEventOutboxStatus getStatus(){return status;} public void setStatus(ProfessionalEventOutboxStatus v){status=v;} public int getAttempts(){return attempts;} public void setAttempts(int v){attempts=v;} public LocalDateTime getAvailableAt(){return availableAt;} public void setAvailableAt(LocalDateTime v){availableAt=v;}
 public LocalDateTime getLockedAt(){return lockedAt;} public void setLockedAt(LocalDateTime v){lockedAt=v;} public String getWorkerId(){return workerId;} public void setWorkerId(String v){workerId=v;} public LocalDateTime getProcessedAt(){return processedAt;} public void setProcessedAt(LocalDateTime v){processedAt=v;}
 public String getLastError(){return lastError;} public void setLastError(String v){lastError=v;} public String getIdempotencyKey(){return idempotencyKey;} public void setIdempotencyKey(String v){idempotencyKey=v;} public Long getVersion(){return version;} public void setVersion(Long v){version=v;}
}