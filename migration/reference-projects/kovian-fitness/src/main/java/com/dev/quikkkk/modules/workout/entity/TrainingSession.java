package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.management.entity.TrainingClass;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.workout.enums.TrainingStatus;
import com.dev.quikkkk.modules.workout.enums.TrainingType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "training_sessions", indexes = {
        @Index(name = "idx_session_start_time", columnList = "start_time"),
        @Index(name = "idx_session_trainer_status", columnList = "trainer_id, training_status"),
        @Index(name = "idx_session_status_end", columnList = "training_status, end_time"),
        @Index(name = "idx_session_type_start", columnList = "training_type, start_time"),
        @Index(name = "idx_session_trainer_start_status", columnList = "trainer_id, start_time, training_status"),
        @Index(name = "idx_session_class_start", columnList = "training_class_id, start_time")
})
public class TrainingSession extends BaseEntity {
    @Enumerated(EnumType.STRING)
    @Column(name = "training_type", nullable = false)
    private TrainingType type;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "max_participants", nullable = false)
    private Integer maxParticipants;

    @Enumerated(EnumType.STRING)
    @Column(name = "training_status", nullable = false)
    private TrainingStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "training_class_id")
    private TrainingClass trainingClass;

    @ManyToOne
    @JoinColumn(name = "trainer_id", nullable = false)
    private TrainerProfile trainer;

    @ManyToMany
    @JoinTable(name = "training_client", joinColumns = @JoinColumn(name = "training_id"), inverseJoinColumns = @JoinColumn(name = "client_id"), indexes = {
            @Index(name = "idx_training_client_training", columnList = "training_id"),
            @Index(name = "idx_training_client_client", columnList = "client_id")
    })
    private Set<ClientProfile> clients = new HashSet<>();

    @OneToMany(mappedBy = "session")
    private Set<Attendance> attendances = new HashSet<>();

    @OneToMany(mappedBy = "session")
    private Set<SessionWaitlist> waitlists = new HashSet<>();

    public TrainingSession() {}

    public TrainingType getType() { return type; }
    public void setType(TrainingType type) { this.type = type; }
    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    public Integer getMaxParticipants() { return maxParticipants; }
    public void setMaxParticipants(Integer maxParticipants) { this.maxParticipants = maxParticipants; }
    public TrainingStatus getStatus() { return status; }
    public void setStatus(TrainingStatus status) { this.status = status; }
    public TrainingClass getTrainingClass() { return trainingClass; }
    public void setTrainingClass(TrainingClass trainingClass) { this.trainingClass = trainingClass; }
    public TrainerProfile getTrainer() { return trainer; }
    public void setTrainer(TrainerProfile trainer) { this.trainer = trainer; }
    public Set<ClientProfile> getClients() { return clients; }
    public void setClients(Set<ClientProfile> clients) { this.clients = clients; }
    public Set<Attendance> getAttendances() { return attendances; }
    public void setAttendances(Set<Attendance> attendances) { this.attendances = attendances; }
    public Set<SessionWaitlist> getWaitlists() { return waitlists; }
    public void setWaitlists(Set<SessionWaitlist> waitlists) { this.waitlists = waitlists; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private String id;
        private LocalDateTime createdDate;
        private LocalDateTime lastModifiedDate;
        private String createdBy;
        private String lastModifiedBy;
        private TrainingType type;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer maxParticipants;
        private TrainingStatus status;
        private TrainingClass trainingClass;
        private TrainerProfile trainer;
        private Set<ClientProfile> clients = new HashSet<>();
        private Set<Attendance> attendances = new HashSet<>();
        private Set<SessionWaitlist> waitlists = new HashSet<>();
        public Builder id(String v) { id = v; return this; }
        public Builder createdDate(LocalDateTime v) { createdDate = v; return this; }
        public Builder lastModifiedDate(LocalDateTime v) { lastModifiedDate = v; return this; }
        public Builder createdBy(String v) { createdBy = v; return this; }
        public Builder lastModifiedBy(String v) { lastModifiedBy = v; return this; }
        public Builder type(TrainingType v) { type = v; return this; }
        public Builder startTime(LocalDateTime v) { startTime = v; return this; }
        public Builder endTime(LocalDateTime v) { endTime = v; return this; }
        public Builder maxParticipants(Integer v) { maxParticipants = v; return this; }
        public Builder status(TrainingStatus v) { status = v; return this; }
        public Builder trainingClass(TrainingClass v) { trainingClass = v; return this; }
        public Builder trainer(TrainerProfile v) { trainer = v; return this; }
        public Builder clients(Set<ClientProfile> v) { clients = v; return this; }
        public Builder attendances(Set<Attendance> v) { attendances = v; return this; }
        public Builder waitlists(Set<SessionWaitlist> v) { waitlists = v; return this; }
        public TrainingSession build() {
            TrainingSession s = new TrainingSession();
            s.setId(id); s.setCreatedDate(createdDate); s.setLastModifiedDate(lastModifiedDate);
            s.setCreatedBy(createdBy); s.setLastModifiedBy(lastModifiedBy);
            s.type = type; s.startTime = startTime; s.endTime = endTime; s.maxParticipants = maxParticipants;
            s.status = status; s.trainingClass = trainingClass; s.trainer = trainer; s.clients = clients;
            s.attendances = attendances; s.waitlists = waitlists;
            return s;
        }
    }
}
