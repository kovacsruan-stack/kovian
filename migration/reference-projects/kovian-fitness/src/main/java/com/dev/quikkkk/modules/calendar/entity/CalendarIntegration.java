package com.dev.quikkkk.modules.calendar.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.calendar.enums.CalendarProvider;
import com.dev.quikkkk.modules.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "calendar_integrations", indexes = {
        @Index(name = "idx_calendar_integration_user_provider", columnList = "user_id,provider", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CalendarIntegration extends BaseEntity {
    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CalendarProvider provider;
    @Column(nullable = false, length = 2048)
    private String encryptedAccessToken;
    @Column(nullable = false, length = 2048)
    private String encryptedRefreshToken;
    @Column(nullable = false)
    private LocalDateTime accessTokenExpiresAt;
    @Column(length = 320)
    private String accountEmail;
    @Builder.Default
    @Column(nullable = false)
    private boolean enabled = true;
    private LocalDateTime lastSyncedAt;
}