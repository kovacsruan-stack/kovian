package com.dev.quikkkk.modules.management.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.management.enums.TrainerTaskPriority;
import com.dev.quikkkk.modules.management.enums.TrainerTaskStatus;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="trainer_tasks", indexes={
 @Index(name="idx_trainer_tasks_assignee_status_due",columnList="assigned_to_user_id,status,due_at"),
 @Index(name="idx_trainer_tasks_client_status",columnList="client_id,status")
})
public class TrainerTask extends BaseEntity {
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="client_id") private ClientProfile client;
 @Column(name="assigned_to_user_id",nullable=false,length=36) private String assignedToUserId;
 @Column(name="title",nullable=false,length=180) private String title;
 @Column(name="description",columnDefinition="TEXT") private String description;
 @Enumerated(EnumType.STRING) @Column(name="priority",nullable=false,length=20) private TrainerTaskPriority priority;
 @Enumerated(EnumType.STRING) @Column(name="status",nullable=false,length=20) private TrainerTaskStatus status;
 @Column(name="source_type",length=40) private String sourceType;
 @Column(name="source_key",length=180) private String sourceKey;
 @Column(name="due_at") private LocalDateTime dueAt;
 @Column(name="snoozed_until") private LocalDateTime snoozedUntil;
 @Column(name="completed_at") private LocalDateTime completedAt;
 public TrainerTask(){super();}
 public ClientProfile getClient(){return client;} public void setClient(ClientProfile v){client=v;}
 public String getAssignedToUserId(){return assignedToUserId;} public void setAssignedToUserId(String v){assignedToUserId=v;}
 public String getTitle(){return title;} public void setTitle(String v){title=v;}
 public String getDescription(){return description;} public void setDescription(String v){description=v;}
 public TrainerTaskPriority getPriority(){return priority;} public void setPriority(TrainerTaskPriority v){priority=v;}
 public TrainerTaskStatus getStatus(){return status;} public void setStatus(TrainerTaskStatus v){status=v;}
 public String getSourceType(){return sourceType;} public void setSourceType(String v){sourceType=v;}
 public String getSourceKey(){return sourceKey;} public void setSourceKey(String v){sourceKey=v;}
 public LocalDateTime getDueAt(){return dueAt;} public void setDueAt(LocalDateTime v){dueAt=v;}
 public LocalDateTime getSnoozedUntil(){return snoozedUntil;} public void setSnoozedUntil(LocalDateTime v){snoozedUntil=v;}
 public LocalDateTime getCompletedAt(){return completedAt;} public void setCompletedAt(LocalDateTime v){completedAt=v;}
}