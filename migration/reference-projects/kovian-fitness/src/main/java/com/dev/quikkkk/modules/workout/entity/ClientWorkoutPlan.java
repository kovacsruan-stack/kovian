package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.workout.enums.ClientWorkoutStatus;
import com.dev.quikkkk.core.exception.BusinessException;
import jakarta.persistence.CascadeType;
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
import java.util.HashSet;
import java.util.Set;

import static com.dev.quikkkk.core.enums.ErrorCode.INVALID_ASSIGNMENT_STATUS;

@Entity
@Table(
        name = "client_workout_plans",
        indexes = {
                @Index(name = "idx_cwp_client", columnList = "client_id"),
                @Index(name = "idx_cwp_plan", columnList = "workout_plan_id"),
                @Index(name = "idx_cwp_status", columnList = "status")
        }
)
public class ClientWorkoutPlan extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id", nullable = false)
    private ClientProfile client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_plan_id", nullable = false)
    private WorkoutPlan workoutPlan;

    @Column(name = "assigned_date", nullable = false)
    private LocalDateTime assignedDate;

    @Column(name = "start_date")
    private LocalDateTime startDate;

    @Column(name = "end_date")
    private LocalDateTime endDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ClientWorkoutStatus status;

    @Column(name = "completion_percentage")
    private Double completionPercentage;

    @OneToMany(mappedBy = "clientWorkoutPlan", cascade = CascadeType.ALL)
    private Set<WorkoutLog> workoutLogs = new HashSet<>();

    public ClientWorkoutPlan() { super(); }

    public ClientWorkoutPlan(ClientProfile client, WorkoutPlan workoutPlan, LocalDateTime assignedDate,
                             LocalDateTime startDate, LocalDateTime endDate, ClientWorkoutStatus status,
                             Double completionPercentage, Set<WorkoutLog> workoutLogs) {
        super();
        this.client = client; this.workoutPlan = workoutPlan; this.assignedDate = assignedDate;
        this.startDate = startDate; this.endDate = endDate; this.status = status;
        this.completionPercentage = completionPercentage;
        this.workoutLogs = workoutLogs == null ? new HashSet<>() : workoutLogs;
    }

    public ClientProfile getClient() { return client; }
    public void setClient(ClientProfile value) { client = value; }
    public WorkoutPlan getWorkoutPlan() { return workoutPlan; }
    public void setWorkoutPlan(WorkoutPlan value) { workoutPlan = value; }
    public LocalDateTime getAssignedDate() { return assignedDate; }
    public void setAssignedDate(LocalDateTime value) { assignedDate = value; }
    public LocalDateTime getStartDate() { return startDate; }
    public void setStartDate(LocalDateTime value) { startDate = value; }
    public LocalDateTime getEndDate() { return endDate; }
    public void setEndDate(LocalDateTime value) { endDate = value; }
    public ClientWorkoutStatus getStatus() { return status; }
    public void setStatus(ClientWorkoutStatus value) { status = value; }
    public Double getCompletionPercentage() { return completionPercentage; }
    public void setCompletionPercentage(Double value) { completionPercentage = value; }
    public Set<WorkoutLog> getWorkoutLogs() { return workoutLogs; }
    public void setWorkoutLogs(Set<WorkoutLog> value) { workoutLogs = value; }

    public void start() {
        ensureStatus(ClientWorkoutStatus.ASSIGNED);
        status = ClientWorkoutStatus.IN_PROGRESS;
        startDate = LocalDateTime.now();
    }

    public void complete() {
        ensureStatus(ClientWorkoutStatus.IN_PROGRESS);
        status = ClientWorkoutStatus.COMPLETED;
        endDate = LocalDateTime.now();
        completionPercentage = 100.0;
    }

    /**
     * Closes an assignment automatically when its scheduled lifecycle expires.
     * Unlike manual completion, this preserves the recorded completion percentage.
     */
    public void expire(LocalDateTime expirationDate) {
        if (status == ClientWorkoutStatus.COMPLETED || status == ClientWorkoutStatus.CANCELLED) {
            throw new BusinessException(INVALID_ASSIGNMENT_STATUS);
        }
        status = ClientWorkoutStatus.COMPLETED;
        endDate = expirationDate;
        if (completionPercentage == null) completionPercentage = 0.0;
    }

    public void cancel() {
        if (status == ClientWorkoutStatus.COMPLETED) throw new BusinessException(INVALID_ASSIGNMENT_STATUS);
        status = ClientWorkoutStatus.CANCELLED;
        endDate = LocalDateTime.now();
    }

    private void ensureStatus(ClientWorkoutStatus expected) {
        if (status != expected) throw new BusinessException(INVALID_ASSIGNMENT_STATUS);
    }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private ClientProfile client; private WorkoutPlan workoutPlan; private LocalDateTime assignedDate;
        private LocalDateTime startDate; private LocalDateTime endDate; private ClientWorkoutStatus status;
        private Double completionPercentage; private Set<WorkoutLog> workoutLogs = new HashSet<>();
        private String id; private LocalDateTime createdDate; private LocalDateTime lastModifiedDate; private String createdBy; private String lastModifiedBy;
        public Builder client(ClientProfile v) { client=v; return this; }
        public Builder workoutPlan(WorkoutPlan v) { workoutPlan=v; return this; }
        public Builder assignedDate(LocalDateTime v) { assignedDate=v; return this; }
        public Builder startDate(LocalDateTime v) { startDate=v; return this; }
        public Builder endDate(LocalDateTime v) { endDate=v; return this; }
        public Builder status(ClientWorkoutStatus v) { status=v; return this; }
        public Builder completionPercentage(Double v) { completionPercentage=v; return this; }
        public Builder workoutLogs(Set<WorkoutLog> v) { workoutLogs=v; return this; }
        public Builder id(String v) { id=v; return this; }
        public Builder createdDate(LocalDateTime v) { createdDate=v; return this; }
        public Builder lastModifiedDate(LocalDateTime v) { lastModifiedDate=v; return this; }
        public Builder createdBy(String v) { createdBy=v; return this; }
        public Builder lastModifiedBy(String v) { lastModifiedBy=v; return this; }
        public ClientWorkoutPlan build() {
            ClientWorkoutPlan r = new ClientWorkoutPlan(client, workoutPlan, assignedDate, startDate, endDate, status, completionPercentage, workoutLogs);
            r.setId(id); r.setCreatedDate(createdDate); r.setLastModifiedDate(lastModifiedDate); r.setCreatedBy(createdBy); r.setLastModifiedBy(lastModifiedBy); return r;
        }
    }
}
