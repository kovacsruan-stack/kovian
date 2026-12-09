package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

@Entity
@Table(name = "attendances", uniqueConstraints = @UniqueConstraint(name = "uk_attendance_client_session", columnNames = {"client_id", "session_id"}), indexes = {
        @Index(name = "idx_attendance_client", columnList = "client_id"),
        @Index(name = "idx_attendance_session", columnList = "session_id"),
        @Index(name = "idx_attendance_checkin_time", columnList = "check_in_time DESC"),
        @Index(name = "idx_attendance_client_session", columnList = "client_id, session_id")
})
public class Attendance extends BaseEntity {
    private LocalDateTime checkInTime;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "client_id") private ClientProfile client;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "session_id") private TrainingSession session;

    public Attendance(){super();}
    public Attendance(LocalDateTime checkInTime, ClientProfile client, TrainingSession session){super();this.checkInTime=checkInTime;this.client=client;this.session=session;}
    public LocalDateTime getCheckInTime(){return checkInTime;} public void setCheckInTime(LocalDateTime v){checkInTime=v;}
    public ClientProfile getClient(){return client;} public void setClient(ClientProfile v){client=v;}
    public TrainingSession getSession(){return session;} public void setSession(TrainingSession v){session=v;}
    public static Builder builder(){return new Builder();}
    public static class Builder{
        private LocalDateTime checkInTime;private ClientProfile client;private TrainingSession session;private String id;private LocalDateTime createdDate,lastModifiedDate;private String createdBy,lastModifiedBy;
        public Builder checkInTime(LocalDateTime v){checkInTime=v;return this;}public Builder client(ClientProfile v){client=v;return this;}public Builder session(TrainingSession v){session=v;return this;}public Builder id(String v){id=v;return this;}public Builder createdDate(LocalDateTime v){createdDate=v;return this;}public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}public Builder createdBy(String v){createdBy=v;return this;}public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public Attendance build(){Attendance r=new Attendance(checkInTime,client,session);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}
    }
}
