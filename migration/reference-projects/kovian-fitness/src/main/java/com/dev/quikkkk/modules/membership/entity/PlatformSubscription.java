package com.dev.quikkkk.modules.membership.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.membership.enums.PaymentCurrency;
import com.dev.quikkkk.modules.membership.enums.PlatformSubscriptionStatus;
import com.dev.quikkkk.modules.user.entity.User;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "platform_subscriptions", indexes = {
        @Index(name = "idx_platform_subscription_user_status", columnList = "user_id, subscription_status"),
        @Index(name = "idx_platform_subscription_period_end", columnList = "current_period_end"),
        @Index(name = "idx_platform_subscription_status", columnList = "subscription_status")
})
public class PlatformSubscription extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "subscription_status", nullable = false, length = 20)
    private PlatformSubscriptionStatus status;

    @Column(name = "monthly_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal monthlyPrice;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false, length = 10)
    private PaymentCurrency currency;

    @Column(name = "current_period_start")
    private LocalDateTime currentPeriodStart;

    @Column(name = "current_period_end")
    private LocalDateTime currentPeriodEnd;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    protected PlatformSubscription() {
        super();
    }

    private PlatformSubscription(User user, PlatformSubscriptionStatus status, BigDecimal monthlyPrice,
                                 PaymentCurrency currency, LocalDateTime currentPeriodStart,
                                 LocalDateTime currentPeriodEnd, LocalDateTime cancelledAt) {
        super();
        this.user = user;
        this.status = status;
        this.monthlyPrice = monthlyPrice;
        this.currency = currency;
        this.currentPeriodStart = currentPeriodStart;
        this.currentPeriodEnd = currentPeriodEnd;
        this.cancelledAt = cancelledAt;
    }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public PlatformSubscriptionStatus getStatus() { return status; }
    public void setStatus(PlatformSubscriptionStatus status) { this.status = status; }
    public BigDecimal getMonthlyPrice() { return monthlyPrice; }
    public void setMonthlyPrice(BigDecimal monthlyPrice) { this.monthlyPrice = monthlyPrice; }
    public PaymentCurrency getCurrency() { return currency; }
    public void setCurrency(PaymentCurrency currency) { this.currency = currency; }
    public LocalDateTime getCurrentPeriodStart() { return currentPeriodStart; }
    public void setCurrentPeriodStart(LocalDateTime currentPeriodStart) { this.currentPeriodStart = currentPeriodStart; }
    public LocalDateTime getCurrentPeriodEnd() { return currentPeriodEnd; }
    public void setCurrentPeriodEnd(LocalDateTime currentPeriodEnd) { this.currentPeriodEnd = currentPeriodEnd; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) { this.cancelledAt = cancelledAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private User user;
        private PlatformSubscriptionStatus status;
        private BigDecimal monthlyPrice;
        private PaymentCurrency currency;
        private LocalDateTime currentPeriodStart;
        private LocalDateTime currentPeriodEnd;
        private LocalDateTime cancelledAt;
        private String id;
        private LocalDateTime createdDate;
        private LocalDateTime lastModifiedDate;
        private String createdBy;
        private String lastModifiedBy;

        public Builder user(User value) { user = value; return this; }
        public Builder status(PlatformSubscriptionStatus value) { status = value; return this; }
        public Builder monthlyPrice(BigDecimal value) { monthlyPrice = value; return this; }
        public Builder currency(PaymentCurrency value) { currency = value; return this; }
        public Builder currentPeriodStart(LocalDateTime value) { currentPeriodStart = value; return this; }
        public Builder currentPeriodEnd(LocalDateTime value) { currentPeriodEnd = value; return this; }
        public Builder cancelledAt(LocalDateTime value) { cancelledAt = value; return this; }
        public Builder id(String value) { id = value; return this; }
        public Builder createdDate(LocalDateTime value) { createdDate = value; return this; }
        public Builder lastModifiedDate(LocalDateTime value) { lastModifiedDate = value; return this; }
        public Builder createdBy(String value) { createdBy = value; return this; }
        public Builder lastModifiedBy(String value) { lastModifiedBy = value; return this; }

        public PlatformSubscription build() {
            PlatformSubscription result = new PlatformSubscription(user, status, monthlyPrice, currency,
                    currentPeriodStart, currentPeriodEnd, cancelledAt);
            result.setId(id);
            result.setCreatedDate(createdDate);
            result.setLastModifiedDate(lastModifiedDate);
            result.setCreatedBy(createdBy);
            result.setLastModifiedBy(lastModifiedBy);
            return result;
        }
    }
}
