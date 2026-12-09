package com.dev.quikkkk.modules.management.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "class_enrollments", indexes = {
        @Index(name = "idx_class_enrollment_class", columnList = "class_id"),
        @Index(name = "idx_class_enrollment_client", columnList = "client_id"),
        @Index(name = "idx_class_enrollment_plan", columnList = "plan_id")
})
public class ClassEnrollment extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id", nullable = false)
    private TrainingClass trainingClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private ClientProfile client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id")
    private CommercialPlan plan;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(nullable = false, length = 20)
    private String status;

    public ClassEnrollment() {
        super();
    }

    public ClassEnrollment(TrainingClass trainingClass, ClientProfile client, CommercialPlan plan,
                           LocalDate startDate, LocalDate endDate, String status) {
        super();
        this.trainingClass = trainingClass;
        this.client = client;
        this.plan = plan;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = status;
    }

    public ClassEnrollment(String id, LocalDateTime createdDate, LocalDateTime lastModifiedDate,
                           String createdBy, String lastModifiedBy, TrainingClass trainingClass,
                           ClientProfile client, CommercialPlan plan, LocalDate startDate,
                           LocalDate endDate, String status) {
        super(id, createdDate, lastModifiedDate, createdBy, lastModifiedBy);
        this.trainingClass = trainingClass;
        this.client = client;
        this.plan = plan;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = status;
    }

    public TrainingClass getTrainingClass() { return trainingClass; }
    public void setTrainingClass(TrainingClass trainingClass) { this.trainingClass = trainingClass; }
    public ClientProfile getClient() { return client; }
    public void setClient(ClientProfile client) { this.client = client; }
    public CommercialPlan getPlan() { return plan; }
    public void setPlan(CommercialPlan plan) { this.plan = plan; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String id;
        private LocalDateTime createdDate;
        private LocalDateTime lastModifiedDate;
        private String createdBy;
        private String lastModifiedBy;
        private TrainingClass trainingClass;
        private ClientProfile client;
        private CommercialPlan plan;
        private LocalDate startDate;
        private LocalDate endDate;
        private String status;

        public Builder id(String value) { id = value; return this; }
        public Builder createdDate(LocalDateTime value) { createdDate = value; return this; }
        public Builder lastModifiedDate(LocalDateTime value) { lastModifiedDate = value; return this; }
        public Builder createdBy(String value) { createdBy = value; return this; }
        public Builder lastModifiedBy(String value) { lastModifiedBy = value; return this; }
        public Builder trainingClass(TrainingClass value) { trainingClass = value; return this; }
        public Builder client(ClientProfile value) { client = value; return this; }
        public Builder plan(CommercialPlan value) { plan = value; return this; }
        public Builder startDate(LocalDate value) { startDate = value; return this; }
        public Builder endDate(LocalDate value) { endDate = value; return this; }
        public Builder status(String value) { status = value; return this; }

        public ClassEnrollment build() {
            return new ClassEnrollment(id, createdDate, lastModifiedDate, createdBy, lastModifiedBy,
                    trainingClass, client, plan, startDate, endDate, status);
        }
    }
}
