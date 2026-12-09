package com.dev.quikkkk.modules.membership.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.membership.enums.PaymentCurrency;
import com.dev.quikkkk.modules.membership.enums.PaymentMethod;
import com.dev.quikkkk.modules.membership.enums.PlatformPaymentStatus;
import com.dev.quikkkk.modules.user.entity.User;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "platform_payments", indexes = {
        @Index(name = "idx_platform_payment_user", columnList = "user_id"),
        @Index(name = "idx_platform_payment_subscription", columnList = "subscription_id"),
        @Index(name = "idx_platform_payment_status", columnList = "payment_status"),
        @Index(name = "idx_platform_payment_due_date", columnList = "due_date")
})
public class PlatformPayment extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subscription_id", nullable = false)
    private PlatformSubscription subscription;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PaymentCurrency currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private PlatformPaymentStatus status = PlatformPaymentStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    private PaymentMethod method = PaymentMethod.OTHER;

    @Column(name = "due_date", nullable = false)
    private LocalDateTime dueDate;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "billing_period_start")
    private LocalDateTime billingPeriodStart;

    @Column(name = "billing_period_end")
    private LocalDateTime billingPeriodEnd;

    @Column(length = 500)
    private String description;

    @Column(name = "transaction_reference", unique = true, length = 180)
    private String transactionReference;

    protected PlatformPayment() {
        super();
    }

    private PlatformPayment(User user, PlatformSubscription subscription, BigDecimal amount,
                            PaymentCurrency currency, PlatformPaymentStatus status,
                            PaymentMethod method, LocalDateTime dueDate, LocalDateTime paidAt,
                            LocalDateTime billingPeriodStart, LocalDateTime billingPeriodEnd,
                            String description, String transactionReference) {
        super();
        this.user = user;
        this.subscription = subscription;
        this.amount = amount;
        this.currency = currency;
        this.status = status == null ? PlatformPaymentStatus.PENDING : status;
        this.method = method == null ? PaymentMethod.OTHER : method;
        this.dueDate = dueDate;
        this.paidAt = paidAt;
        this.billingPeriodStart = billingPeriodStart;
        this.billingPeriodEnd = billingPeriodEnd;
        this.description = description;
        this.transactionReference = transactionReference;
    }

    public User getUser() { return user; }
    public PlatformSubscription getSubscription() { return subscription; }
    public BigDecimal getAmount() { return amount; }
    public PaymentCurrency getCurrency() { return currency; }
    public PlatformPaymentStatus getStatus() { return status; }
    public void setStatus(PlatformPaymentStatus status) { this.status = status; }
    public PaymentMethod getMethod() { return method; }
    public void setMethod(PaymentMethod method) { this.method = method; }
    public LocalDateTime getDueDate() { return dueDate; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
    public LocalDateTime getBillingPeriodStart() { return billingPeriodStart; }
    public void setBillingPeriodStart(LocalDateTime billingPeriodStart) { this.billingPeriodStart = billingPeriodStart; }
    public LocalDateTime getBillingPeriodEnd() { return billingPeriodEnd; }
    public void setBillingPeriodEnd(LocalDateTime billingPeriodEnd) { this.billingPeriodEnd = billingPeriodEnd; }
    public String getDescription() { return description; }
    public String getTransactionReference() { return transactionReference; }
    public void setTransactionReference(String transactionReference) { this.transactionReference = transactionReference; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private User user;
        private PlatformSubscription subscription;
        private BigDecimal amount;
        private PaymentCurrency currency;
        private PlatformPaymentStatus status = PlatformPaymentStatus.PENDING;
        private PaymentMethod method = PaymentMethod.OTHER;
        private LocalDateTime dueDate;
        private LocalDateTime paidAt;
        private LocalDateTime billingPeriodStart;
        private LocalDateTime billingPeriodEnd;
        private String description;
        private String transactionReference;

        public Builder user(User v) { user = v; return this; }
        public Builder subscription(PlatformSubscription v) { subscription = v; return this; }
        public Builder amount(BigDecimal v) { amount = v; return this; }
        public Builder currency(PaymentCurrency v) { currency = v; return this; }
        public Builder status(PlatformPaymentStatus v) { status = v; return this; }
        public Builder method(PaymentMethod v) { method = v; return this; }
        public Builder dueDate(LocalDateTime v) { dueDate = v; return this; }
        public Builder paidAt(LocalDateTime v) { paidAt = v; return this; }
        public Builder billingPeriodStart(LocalDateTime v) { billingPeriodStart = v; return this; }
        public Builder billingPeriodEnd(LocalDateTime v) { billingPeriodEnd = v; return this; }
        public Builder description(String v) { description = v; return this; }
        public Builder transactionReference(String v) { transactionReference = v; return this; }

        public PlatformPayment build() {
            return new PlatformPayment(user, subscription, amount, currency, status, method, dueDate, paidAt,
                    billingPeriodStart, billingPeriodEnd, description, transactionReference);
        }
    }
}
