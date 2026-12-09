package com.dev.quikkkk.modules.membership.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.membership.enums.PaymentCurrency;
import com.dev.quikkkk.modules.membership.enums.PaymentMethod;
import com.dev.quikkkk.modules.membership.enums.PaymentStatus;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
public class Payment extends BaseEntity {
    @Column(name = "amount", nullable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false)
    private PaymentCurrency currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false)
    private PaymentMethod method = PaymentMethod.OTHER;

    @Column(name = "payment_date", nullable = false)
    private LocalDateTime paymentDate;

    @Column(name = "due_date")
    private LocalDateTime dueDate;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "transaction_hash", unique = true)
    private String transactionHash;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id", nullable = false)
    private ClientProfile client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "membership_id")
    private Membership membership;

    public Payment() {
        super();
    }

    public Payment(BigDecimal amount, PaymentCurrency currency, PaymentStatus status, PaymentMethod method,
                   LocalDateTime paymentDate, LocalDateTime dueDate, LocalDateTime paidAt, String description,
                   String transactionHash, ClientProfile client, Membership membership) {
        super();
        this.amount = amount;
        this.currency = currency;
        this.status = status != null ? status : PaymentStatus.PENDING;
        this.method = method != null ? method : PaymentMethod.OTHER;
        this.paymentDate = paymentDate;
        this.dueDate = dueDate;
        this.paidAt = paidAt;
        this.description = description;
        this.transactionHash = transactionHash;
        this.client = client;
        this.membership = membership;
    }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public PaymentCurrency getCurrency() { return currency; }
    public void setCurrency(PaymentCurrency currency) { this.currency = currency; }
    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }
    public PaymentMethod getMethod() { return method; }
    public void setMethod(PaymentMethod method) { this.method = method; }
    public LocalDateTime getPaymentDate() { return paymentDate; }
    public void setPaymentDate(LocalDateTime paymentDate) { this.paymentDate = paymentDate; }
    public LocalDateTime getDueDate() { return dueDate; }
    public void setDueDate(LocalDateTime dueDate) { this.dueDate = dueDate; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getTransactionHash() { return transactionHash; }
    public void setTransactionHash(String transactionHash) { this.transactionHash = transactionHash; }
    public ClientProfile getClient() { return client; }
    public void setClient(ClientProfile client) { this.client = client; }
    public Membership getMembership() { return membership; }
    public void setMembership(Membership membership) { this.membership = membership; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private BigDecimal amount;
        private PaymentCurrency currency;
        private PaymentStatus status = PaymentStatus.PENDING;
        private PaymentMethod method = PaymentMethod.OTHER;
        private LocalDateTime paymentDate;
        private LocalDateTime dueDate;
        private LocalDateTime paidAt;
        private String description;
        private String transactionHash;
        private ClientProfile client;
        private Membership membership;
        private String id;
        private LocalDateTime createdDate;
        private LocalDateTime lastModifiedDate;
        private String createdBy;
        private String lastModifiedBy;

        public Builder amount(BigDecimal value) { this.amount = value; return this; }
        public Builder currency(PaymentCurrency value) { this.currency = value; return this; }
        public Builder status(PaymentStatus value) { this.status = value; return this; }
        public Builder method(PaymentMethod value) { this.method = value; return this; }
        public Builder paymentDate(LocalDateTime value) { this.paymentDate = value; return this; }
        public Builder dueDate(LocalDateTime value) { this.dueDate = value; return this; }
        public Builder paidAt(LocalDateTime value) { this.paidAt = value; return this; }
        public Builder description(String value) { this.description = value; return this; }
        public Builder transactionHash(String value) { this.transactionHash = value; return this; }
        public Builder client(ClientProfile value) { this.client = value; return this; }
        public Builder membership(Membership value) { this.membership = value; return this; }
        public Builder id(String value) { this.id = value; return this; }
        public Builder createdDate(LocalDateTime value) { this.createdDate = value; return this; }
        public Builder lastModifiedDate(LocalDateTime value) { this.lastModifiedDate = value; return this; }
        public Builder createdBy(String value) { this.createdBy = value; return this; }
        public Builder lastModifiedBy(String value) { this.lastModifiedBy = value; return this; }

        public Payment build() {
            Payment result = new Payment(amount, currency, status, method, paymentDate, dueDate, paidAt,
                    description, transactionHash, client, membership);
            result.setId(id);
            result.setCreatedDate(createdDate);
            result.setLastModifiedDate(lastModifiedDate);
            result.setCreatedBy(createdBy);
            result.setLastModifiedBy(lastModifiedBy);
            return result;
        }
    }
}
