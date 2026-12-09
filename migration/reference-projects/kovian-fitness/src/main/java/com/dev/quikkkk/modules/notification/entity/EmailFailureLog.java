package com.dev.quikkkk.modules.notification.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.notification.enums.EmailType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "email_failure_log")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EmailFailureLog extends BaseEntity {
    @Column(name = "recipient_email", nullable = false) private String recipientEmail;
    @Enumerated(EnumType.STRING) @Column(name = "email_type", nullable = false) private EmailType emailType;
    @Column(name = "email_content", columnDefinition = "TEXT") private String emailContent;
    @Column(name = "failure_reason", nullable = false) private String failureReason;
    @Column(name = "error_message", columnDefinition = "TEXT") private String errorMessage;
    @Column(name = "attempt_count", nullable = false) private Integer attemptCount = 0;
    @Column(name = "retry_scheduled", nullable = false) private Boolean retryScheduled = false;
    @Column(name = "next_retry_at") private LocalDateTime nextRetryAt;
    @Column(name = "last_attempt_at") private LocalDateTime lastAttemptAt;

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String recipientEmail;
        private EmailType emailType;
        private String emailContent;
        private String failureReason;
        private String errorMessage;
        private Integer attemptCount = 0;
        private Boolean retryScheduled = false;
        private LocalDateTime nextRetryAt;
        private LocalDateTime lastAttemptAt;
        private String id;
        private LocalDateTime createdDate;
        private LocalDateTime lastModifiedDate;
        private String createdBy;
        private String lastModifiedBy;

        public Builder recipientEmail(String value) { this.recipientEmail = value; return this; }
        public Builder emailType(EmailType value) { this.emailType = value; return this; }
        public Builder emailContent(String value) { this.emailContent = value; return this; }
        public Builder failureReason(String value) { this.failureReason = value; return this; }
        public Builder errorMessage(String value) { this.errorMessage = value; return this; }
        public Builder attemptCount(Integer value) { this.attemptCount = value; return this; }
        public Builder retryScheduled(Boolean value) { this.retryScheduled = value; return this; }
        public Builder nextRetryAt(LocalDateTime value) { this.nextRetryAt = value; return this; }
        public Builder lastAttemptAt(LocalDateTime value) { this.lastAttemptAt = value; return this; }
        public Builder id(String value) { this.id = value; return this; }
        public Builder createdDate(LocalDateTime value) { this.createdDate = value; return this; }
        public Builder lastModifiedDate(LocalDateTime value) { this.lastModifiedDate = value; return this; }
        public Builder createdBy(String value) { this.createdBy = value; return this; }
        public Builder lastModifiedBy(String value) { this.lastModifiedBy = value; return this; }

        public EmailFailureLog build() {
            EmailFailureLog entity = new EmailFailureLog();
            entity.setId(id);
            entity.setCreatedDate(createdDate);
            entity.setLastModifiedDate(lastModifiedDate);
            entity.setCreatedBy(createdBy);
            entity.setLastModifiedBy(lastModifiedBy);
            entity.recipientEmail = recipientEmail;
            entity.emailType = emailType;
            entity.emailContent = emailContent;
            entity.failureReason = failureReason;
            entity.errorMessage = errorMessage;
            entity.attemptCount = attemptCount;
            entity.retryScheduled = retryScheduled;
            entity.nextRetryAt = nextRetryAt;
            entity.lastAttemptAt = lastAttemptAt;
            return entity;
        }
    }
}
