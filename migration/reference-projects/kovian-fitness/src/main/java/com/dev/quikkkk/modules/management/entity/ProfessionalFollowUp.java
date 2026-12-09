package com.dev.quikkkk.modules.management.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.LocalDate;

@Entity
@Table(name = "professional_follow_ups", indexes = {
        @Index(name = "idx_followup_client_status", columnList = "client_id,status,due_date"),
        @Index(name = "idx_followup_assignee_status", columnList = "assigned_to,status,due_date")
})
public class ProfessionalFollowUp extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private com.dev.quikkkk.modules.user.entity.ClientProfile client;

    @Column(nullable = false, length = 200) private String title;
    @Column(columnDefinition = "TEXT") private String description;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private FollowUpStatus status = FollowUpStatus.OPEN;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private FollowUpPriority priority = FollowUpPriority.MEDIUM;
    @Column(name = "due_date") private LocalDateTime dueDate;
    @Column(name = "completed_date") private LocalDateTime completedDate;
    @Column(name = "last_due_notification_date") private LocalDate lastDueNotificationDate;
    @Column(name = "assigned_to", length = 36) private String assignedTo;
    @Column(name = "source_code", length = 80) private String sourceCode;
    @Column(name = "source_reference", length = 120) private String sourceReference;
    @Column(name = "idempotency_key", nullable = false, unique = true, length = 180) private String idempotencyKey;
    @Version @Column(nullable = false) private Long version;

    public ProfessionalFollowUp() { super(); }
    public com.dev.quikkkk.modules.user.entity.ClientProfile getClient(){return client;}
    public void setClient(com.dev.quikkkk.modules.user.entity.ClientProfile v){client=v;}
    public String getTitle(){return title;} public void setTitle(String v){title=v;}
    public String getDescription(){return description;} public void setDescription(String v){description=v;}
    public FollowUpStatus getStatus(){return status;} public void setStatus(FollowUpStatus v){status=v;}
    public FollowUpPriority getPriority(){return priority;} public void setPriority(FollowUpPriority v){priority=v;}
    public LocalDateTime getDueDate(){return dueDate;} public void setDueDate(LocalDateTime v){dueDate=v;}
    public LocalDateTime getCompletedDate(){return completedDate;} public void setCompletedDate(LocalDateTime v){completedDate=v;}
    public LocalDate getLastDueNotificationDate(){return lastDueNotificationDate;} public void setLastDueNotificationDate(LocalDate v){lastDueNotificationDate=v;}
    public String getAssignedTo(){return assignedTo;} public void setAssignedTo(String v){assignedTo=v;}
    public String getSourceCode(){return sourceCode;} public void setSourceCode(String v){sourceCode=v;}
    public String getSourceReference(){return sourceReference;} public void setSourceReference(String v){sourceReference=v;}
    public String getIdempotencyKey(){return idempotencyKey;} public void setIdempotencyKey(String v){idempotencyKey=v;}
    public Long getVersion(){return version;} public void setVersion(Long v){version=v;}
}
