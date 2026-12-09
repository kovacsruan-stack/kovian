package com.dev.quikkkk.modules.notification.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.notification.enums.NotificationPriority;
import com.dev.quikkkk.modules.notification.enums.NotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notification_recipient", columnList = "recipient_id"),
        @Index(name = "idx_notification_read", columnList = "is_read"),
        @Index(name = "idx_notification_created", columnList = "created_date DESC"),
        @Index(name = "idx_notification_type", columnList = "notification_type")
})
public class Notification extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "recipient_id", nullable = false) private User recipient;
    @Enumerated(EnumType.STRING) @Column(name = "notification_type", nullable = false) private NotificationType type;
    @Enumerated(EnumType.STRING) @Column(name = "priority", nullable = false) private NotificationPriority priority;
    @Column(name = "title", nullable = false, length = 200) private String title;
    @Column(name = "message", nullable = false, columnDefinition = "TEXT") private String message;
    @Column(name = "is_read", nullable = false) private boolean read;
    @Column(name = "read_at") private LocalDateTime readAt;
    @Column(name = "action_url") private String actionUrl;
    @Column(name = "reference_id") private String referenceId;
    @Column(name = "reference_type") private String referenceType;
    @Column(name = "scheduled_for") private LocalDateTime scheduledFor;
    @Column(name = "sent", nullable = false) private boolean sent;
    @Column(name = "sent_at") private LocalDateTime sentAt;

    public Notification(){super();}
    public Notification(User recipient, NotificationType type, NotificationPriority priority, String title, String message, boolean read, LocalDateTime readAt, String actionUrl, String referenceId, String referenceType, LocalDateTime scheduledFor, boolean sent, LocalDateTime sentAt){super();this.recipient=recipient;this.type=type;this.priority=priority;this.title=title;this.message=message;this.read=read;this.readAt=readAt;this.actionUrl=actionUrl;this.referenceId=referenceId;this.referenceType=referenceType;this.scheduledFor=scheduledFor;this.sent=sent;this.sentAt=sentAt;}
    public User getRecipient(){return recipient;} public void setRecipient(User v){recipient=v;}
    public NotificationType getType(){return type;} public void setType(NotificationType v){type=v;}
    public NotificationPriority getPriority(){return priority;} public void setPriority(NotificationPriority v){priority=v;}
    public String getTitle(){return title;} public void setTitle(String v){title=v;}
    public String getMessage(){return message;} public void setMessage(String v){message=v;}
    public boolean isRead(){return read;} public void setRead(boolean v){read=v;}
    public LocalDateTime getReadAt(){return readAt;} public void setReadAt(LocalDateTime v){readAt=v;}
    public String getActionUrl(){return actionUrl;} public void setActionUrl(String v){actionUrl=v;}
    public String getReferenceId(){return referenceId;} public void setReferenceId(String v){referenceId=v;}
    public String getReferenceType(){return referenceType;} public void setReferenceType(String v){referenceType=v;}
    public LocalDateTime getScheduledFor(){return scheduledFor;} public void setScheduledFor(LocalDateTime v){scheduledFor=v;}
    public boolean isSent(){return sent;} public void setSent(boolean v){sent=v;}
    public LocalDateTime getSentAt(){return sentAt;} public void setSentAt(LocalDateTime v){sentAt=v;}
    public static Builder builder(){return new Builder();}
    public static class Builder{
        private User recipient;private NotificationType type;private NotificationPriority priority;private String title,message;private boolean read;private LocalDateTime readAt;private String actionUrl,referenceId,referenceType;private LocalDateTime scheduledFor;private boolean sent;private LocalDateTime sentAt;private String id;private LocalDateTime createdDate,lastModifiedDate;private String createdBy,lastModifiedBy;
        public Builder recipient(User v){recipient=v;return this;}public Builder type(NotificationType v){type=v;return this;}public Builder priority(NotificationPriority v){priority=v;return this;}public Builder title(String v){title=v;return this;}public Builder message(String v){message=v;return this;}public Builder read(boolean v){read=v;return this;}public Builder readAt(LocalDateTime v){readAt=v;return this;}public Builder actionUrl(String v){actionUrl=v;return this;}public Builder referenceId(String v){referenceId=v;return this;}public Builder referenceType(String v){referenceType=v;return this;}public Builder scheduledFor(LocalDateTime v){scheduledFor=v;return this;}public Builder sent(boolean v){sent=v;return this;}public Builder sentAt(LocalDateTime v){sentAt=v;return this;}public Builder id(String v){id=v;return this;}public Builder createdDate(LocalDateTime v){createdDate=v;return this;}public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}public Builder createdBy(String v){createdBy=v;return this;}public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public Notification build(){Notification r=new Notification(recipient,type,priority,title,message,read,readAt,actionUrl,referenceId,referenceType,scheduledFor,sent,sentAt);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}
    }
}
