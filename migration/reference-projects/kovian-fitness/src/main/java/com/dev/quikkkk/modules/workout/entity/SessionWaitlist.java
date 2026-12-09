package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.workout.enums.WaitlistStatus;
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
@Table(name = "session_waitlist", indexes = @Index(name = "idx_waitlist_session_status_pos", columnList = "session_id, status, position"))
public class SessionWaitlist extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "session_id", nullable = false) private TrainingSession session;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "client_id", nullable = false) private ClientProfile client;
    @Column(name = "position", nullable = false) private Integer position;
    @Enumerated(EnumType.STRING) @Column(name = "status", nullable = false) private WaitlistStatus status;
    @Column(name = "joined_at", nullable = false) private LocalDateTime joinedAt;

    public SessionWaitlist(){super();}
    public SessionWaitlist(TrainingSession session, ClientProfile client, Integer position, WaitlistStatus status, LocalDateTime joinedAt){super();this.session=session;this.client=client;this.position=position;this.status=status;this.joinedAt=joinedAt;}
    public TrainingSession getSession(){return session;} public void setSession(TrainingSession v){session=v;}
    public ClientProfile getClient(){return client;} public void setClient(ClientProfile v){client=v;}
    public Integer getPosition(){return position;} public void setPosition(Integer v){position=v;}
    public WaitlistStatus getStatus(){return status;} public void setStatus(WaitlistStatus v){status=v;}
    public LocalDateTime getJoinedAt(){return joinedAt;} public void setJoinedAt(LocalDateTime v){joinedAt=v;}
    public static Builder builder(){return new Builder();}
    public static class Builder{
        private TrainingSession session;private ClientProfile client;private Integer position;private WaitlistStatus status;private LocalDateTime joinedAt;private String id;private LocalDateTime createdDate,lastModifiedDate;private String createdBy,lastModifiedBy;
        public Builder session(TrainingSession v){session=v;return this;}public Builder client(ClientProfile v){client=v;return this;}public Builder position(Integer v){position=v;return this;}public Builder status(WaitlistStatus v){status=v;return this;}public Builder joinedAt(LocalDateTime v){joinedAt=v;return this;}public Builder id(String v){id=v;return this;}public Builder createdDate(LocalDateTime v){createdDate=v;return this;}public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}public Builder createdBy(String v){createdBy=v;return this;}public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public SessionWaitlist build(){SessionWaitlist r=new SessionWaitlist(session,client,position,status,joinedAt);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}
    }
}
