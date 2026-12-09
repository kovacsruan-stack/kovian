package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.workout.enums.ReplacementCreditStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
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
@Table(name = "replacement_credits", indexes = {
        @Index(name = "idx_replacement_credit_client_status", columnList = "client_id, status"),
        @Index(name = "idx_replacement_credit_valid_until", columnList = "valid_until"),
        @Index(name = "idx_replacement_credit_source_session", columnList = "source_session_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReplacementCredit extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "client_id", nullable = false) private ClientProfile client;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "source_session_id", nullable = false) private TrainingSession sourceSession;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "used_session_id") private TrainingSession usedSession;
    @Enumerated(EnumType.STRING) @Column(name = "status", nullable = false, length = 20) private ReplacementCreditStatus status;
    @Column(name = "granted_at", nullable = false) private LocalDateTime grantedAt;
    @Column(name = "valid_until", nullable = false) private LocalDateTime validUntil;
    @Column(name = "used_at") private LocalDateTime usedAt;
    @Column(name = "reason", nullable = false, length = 120) private String reason;
}