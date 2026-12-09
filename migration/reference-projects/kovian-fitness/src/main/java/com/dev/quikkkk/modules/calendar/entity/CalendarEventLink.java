package com.dev.quikkkk.modules.calendar.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.workout.entity.TrainingSession;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "calendar_event_links", indexes = {
        @Index(name = "idx_calendar_event_link_unique", columnList = "integration_id,session_id", unique = true),
        @Index(name = "idx_calendar_event_external", columnList = "integration_id,external_event_id")
})
public class CalendarEventLink extends BaseEntity {
    @ManyToOne(optional = false)
    @JoinColumn(name = "integration_id", nullable = false)
    private CalendarIntegration integration;
    @ManyToOne(optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private TrainingSession session;
    @Column(name = "external_event_id", nullable = false, length = 512)
    private String externalEventId;
    @Column(length = 128)
    private String externalVersion;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SyncStatus status;

    public CalendarEventLink() { super(); }
    public CalendarEventLink(CalendarIntegration integration, TrainingSession session, String externalEventId, String externalVersion, SyncStatus status) {
        super(); this.integration = integration; this.session = session; this.externalEventId = externalEventId; this.externalVersion = externalVersion; this.status = status;
    }
    public CalendarIntegration getIntegration() { return integration; }
    public void setIntegration(CalendarIntegration v) { integration = v; }
    public TrainingSession getSession() { return session; }
    public void setSession(TrainingSession v) { session = v; }
    public String getExternalEventId() { return externalEventId; }
    public void setExternalEventId(String v) { externalEventId = v; }
    public String getExternalVersion() { return externalVersion; }
    public void setExternalVersion(String v) { externalVersion = v; }
    public SyncStatus getStatus() { return status; }
    public void setStatus(SyncStatus v) { status = v; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private CalendarIntegration integration; private TrainingSession session; private String externalEventId; private String externalVersion; private SyncStatus status;
        public Builder integration(CalendarIntegration v) { integration=v; return this; }
        public Builder session(TrainingSession v) { session=v; return this; }
        public Builder externalEventId(String v) { externalEventId=v; return this; }
        public Builder externalVersion(String v) { externalVersion=v; return this; }
        public Builder status(SyncStatus v) { status=v; return this; }
        public CalendarEventLink build() { return new CalendarEventLink(integration, session, externalEventId, externalVersion, status); }
    }
    public enum SyncStatus { SYNCED, DELETED, ERROR }
}
