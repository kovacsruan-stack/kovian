package com.dev.quikkkk.modules.management.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.membership.entity.Membership;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "contracts")
public class Contract extends BaseEntity {
    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false, length = 40)
    private String version;

    @Column(nullable = false)
    private boolean active;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private ClientProfile client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "membership_id")
    private Membership membership;

    @Column(name = "accepted_at")
    private LocalDateTime acceptedAt;

    @Column(name = "accepted_by_user_id")
    private String acceptedByUserId;

    public Contract() {
        super();
    }

    public Contract(String title, String content, String version, boolean active,
                    ClientProfile client, Membership membership, LocalDateTime acceptedAt,
                    String acceptedByUserId) {
        super();
        this.title = title;
        this.content = content;
        this.version = version;
        this.active = active;
        this.client = client;
        this.membership = membership;
        this.acceptedAt = acceptedAt;
        this.acceptedByUserId = acceptedByUserId;
    }

    public Contract(String id, LocalDateTime createdDate, LocalDateTime lastModifiedDate,
                    String createdBy, String lastModifiedBy, String title, String content,
                    String version, boolean active, ClientProfile client, Membership membership,
                    LocalDateTime acceptedAt, String acceptedByUserId) {
        super(id, createdDate, lastModifiedDate, createdBy, lastModifiedBy);
        this.title = title;
        this.content = content;
        this.version = version;
        this.active = active;
        this.client = client;
        this.membership = membership;
        this.acceptedAt = acceptedAt;
        this.acceptedByUserId = acceptedByUserId;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public ClientProfile getClient() { return client; }
    public void setClient(ClientProfile client) { this.client = client; }
    public Membership getMembership() { return membership; }
    public void setMembership(Membership membership) { this.membership = membership; }
    public LocalDateTime getAcceptedAt() { return acceptedAt; }
    public void setAcceptedAt(LocalDateTime acceptedAt) { this.acceptedAt = acceptedAt; }
    public String getAcceptedByUserId() { return acceptedByUserId; }
    public void setAcceptedByUserId(String acceptedByUserId) { this.acceptedByUserId = acceptedByUserId; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String id;
        private LocalDateTime createdDate;
        private LocalDateTime lastModifiedDate;
        private String createdBy;
        private String lastModifiedBy;
        private String title;
        private String content;
        private String version;
        private boolean active;
        private ClientProfile client;
        private Membership membership;
        private LocalDateTime acceptedAt;
        private String acceptedByUserId;

        public Builder id(String value) { id = value; return this; }
        public Builder createdDate(LocalDateTime value) { createdDate = value; return this; }
        public Builder lastModifiedDate(LocalDateTime value) { lastModifiedDate = value; return this; }
        public Builder createdBy(String value) { createdBy = value; return this; }
        public Builder lastModifiedBy(String value) { lastModifiedBy = value; return this; }
        public Builder title(String value) { title = value; return this; }
        public Builder content(String value) { content = value; return this; }
        public Builder version(String value) { version = value; return this; }
        public Builder active(boolean value) { active = value; return this; }
        public Builder client(ClientProfile value) { client = value; return this; }
        public Builder membership(Membership value) { membership = value; return this; }
        public Builder acceptedAt(LocalDateTime value) { acceptedAt = value; return this; }
        public Builder acceptedByUserId(String value) { acceptedByUserId = value; return this; }

        public Contract build() {
            return new Contract(id, createdDate, lastModifiedDate, createdBy, lastModifiedBy,
                    title, content, version, active, client, membership, acceptedAt, acceptedByUserId);
        }
    }
}
