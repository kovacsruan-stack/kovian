package com.dev.quikkkk.modules.membership.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.management.entity.CommercialPlan;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.dev.quikkkk.modules.membership.enums.MembershipStatus;
import com.dev.quikkkk.modules.membership.enums.MembershipType;

@Entity
@Table(name = "memberships", indexes = {
        @Index(name = "idx_membership_client_status", columnList = "client_id, membership_status"),
        @Index(name = "idx_membership_end_date", columnList = "end_date"),
        @Index(name = "idx_membership_status_freeze", columnList = "membership_status, freeze_date"),
        @Index(name = "idx_membership_type", columnList = "membership_type"),
        @Index(name = "idx_membership_client_created", columnList = "client_id, created_date DESC"),
        @Index(name = "idx_membership_plan", columnList = "plan_id")
})
public class Membership extends BaseEntity {
    @Enumerated(EnumType.STRING)
    @Column(name = "membership_type", nullable = false)
    private MembershipType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "membership_status", nullable = false)
    private MembershipStatus status;

    @Column(name = "start_date")
    private LocalDateTime startDate;

    @Column(name = "end_date")
    private LocalDateTime endDate;

    @Column(name = "visits_left")
    private Integer visitsLeft;

    @Column(name = "freeze_date")
    private LocalDateTime freezeDate;

    @Column(name = "duration_months")
    private Integer durationMonths;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id")
    private CommercialPlan plan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id")
    private ClientProfile client;

    @OneToMany(mappedBy = "membership")
    private List<Payment> payments = new ArrayList<>();

    public Membership() {
        super();
    }

    public Membership(MembershipType type, MembershipStatus status, LocalDateTime startDate, LocalDateTime endDate,
                      Integer visitsLeft, LocalDateTime freezeDate, Integer durationMonths, CommercialPlan plan,
                      ClientProfile client, List<Payment> payments) {
        super();
        this.type = type;
        this.status = status;
        this.startDate = startDate;
        this.endDate = endDate;
        this.visitsLeft = visitsLeft;
        this.freezeDate = freezeDate;
        this.durationMonths = durationMonths;
        this.plan = plan;
        this.client = client;
        this.payments = payments != null ? payments : new ArrayList<>();
    }

    public MembershipType getType() { return type; }
    public void setType(MembershipType type) { this.type = type; }
    public MembershipStatus getStatus() { return status; }
    public void setStatus(MembershipStatus status) { this.status = status; }
    public LocalDateTime getStartDate() { return startDate; }
    public void setStartDate(LocalDateTime startDate) { this.startDate = startDate; }
    public LocalDateTime getEndDate() { return endDate; }
    public void setEndDate(LocalDateTime endDate) { this.endDate = endDate; }
    public Integer getVisitsLeft() { return visitsLeft; }
    public void setVisitsLeft(Integer visitsLeft) { this.visitsLeft = visitsLeft; }
    public LocalDateTime getFreezeDate() { return freezeDate; }
    public void setFreezeDate(LocalDateTime freezeDate) { this.freezeDate = freezeDate; }
    public Integer getDurationMonths() { return durationMonths; }
    public void setDurationMonths(Integer durationMonths) { this.durationMonths = durationMonths; }
    public CommercialPlan getPlan() { return plan; }
    public void setPlan(CommercialPlan plan) { this.plan = plan; }
    public ClientProfile getClient() { return client; }
    public void setClient(ClientProfile client) { this.client = client; }
    public List<Payment> getPayments() { return payments; }
    public void setPayments(List<Payment> payments) { this.payments = payments; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private MembershipType type;
        private MembershipStatus status;
        private LocalDateTime startDate;
        private LocalDateTime endDate;
        private Integer visitsLeft;
        private LocalDateTime freezeDate;
        private Integer durationMonths;
        private CommercialPlan plan;
        private ClientProfile client;
        private List<Payment> payments = new ArrayList<>();
        private String id;
        private LocalDateTime createdDate;
        private LocalDateTime lastModifiedDate;
        private String createdBy;
        private String lastModifiedBy;

        public Builder type(MembershipType value) { this.type = value; return this; }
        public Builder status(MembershipStatus value) { this.status = value; return this; }
        public Builder startDate(LocalDateTime value) { this.startDate = value; return this; }
        public Builder endDate(LocalDateTime value) { this.endDate = value; return this; }
        public Builder visitsLeft(Integer value) { this.visitsLeft = value; return this; }
        public Builder freezeDate(LocalDateTime value) { this.freezeDate = value; return this; }
        public Builder durationMonths(Integer value) { this.durationMonths = value; return this; }
        public Builder plan(CommercialPlan value) { this.plan = value; return this; }
        public Builder client(ClientProfile value) { this.client = value; return this; }
        public Builder payments(List<Payment> value) { this.payments = value; return this; }
        public Builder id(String value) { this.id = value; return this; }
        public Builder createdDate(LocalDateTime value) { this.createdDate = value; return this; }
        public Builder lastModifiedDate(LocalDateTime value) { this.lastModifiedDate = value; return this; }
        public Builder createdBy(String value) { this.createdBy = value; return this; }
        public Builder lastModifiedBy(String value) { this.lastModifiedBy = value; return this; }

        public Membership build() {
            Membership result = new Membership(type, status, startDate, endDate, visitsLeft, freezeDate,
                    durationMonths, plan, client, payments);
            result.setId(id);
            result.setCreatedDate(createdDate);
            result.setLastModifiedDate(lastModifiedDate);
            result.setCreatedBy(createdBy);
            result.setLastModifiedBy(lastModifiedBy);
            return result;
        }
    }
}
