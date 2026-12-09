package com.dev.quikkkk.modules.auth.entity;

import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.auth.enums.TokenType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NoResultException;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "verification_tokens",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"user_id", "token_type", "used"})
        },
        indexes = {
                @Index(name = "idx_token_value", columnList = "token", unique = true),
                @Index(name = "idx_token_user_type", columnList = "user_id, token_type"),
                @Index(name = "idx_token_expires_used", columnList = "expires_at, used"),
                @Index(name = "idx_token_used", columnList = "used")
        }
)
@EntityListeners(AuditingEntityListener.class)
public class VerificationToken {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private String id;

    @Column(name = "token", nullable = false, unique = true)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(name = "token_type", nullable = false)
    private TokenType type;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "used", nullable = false)
    private boolean used;

    public VerificationToken() { }
    public VerificationToken(String id, String token, TokenType type, User user, LocalDateTime expiresAt, boolean used) {
        this.id = id; this.token = token; this.type = type; this.user = user; this.expiresAt = expiresAt; this.used = used;
    }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private String id; private String token; private TokenType type; private User user; private LocalDateTime expiresAt; private boolean used;
        public Builder id(String value) { this.id = value; return this; }
        public Builder token(String value) { this.token = value; return this; }
        public Builder type(TokenType value) { this.type = value; return this; }
        public Builder user(User value) { this.user = value; return this; }
        public Builder expiresAt(LocalDateTime value) { this.expiresAt = value; return this; }
        public Builder used(boolean value) { this.used = value; return this; }
        public VerificationToken build() { return new VerificationToken(id, token, type, user, expiresAt, used); }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public TokenType getType() { return type; }
    public void setType(TokenType type) { this.type = type; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public boolean isUsed() { return used; }
    public void setUsed(boolean used) { this.used = used; }
}
