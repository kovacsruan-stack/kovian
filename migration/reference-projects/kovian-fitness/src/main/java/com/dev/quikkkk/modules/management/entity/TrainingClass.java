package com.dev.quikkkk.modules.management.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.workout.enums.TrainingType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "training_classes", indexes = {
        @Index(name = "idx_training_class_trainer_active", columnList = "trainer_id, active"),
        @Index(name = "idx_training_class_day_time", columnList = "day_of_week, start_time")
})
public class TrainingClass extends BaseEntity {
    @Column(nullable = false, length = 120)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "training_type", nullable = false, length = 30)
    private TrainingType trainingType;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 20)
    private DayOfWeek dayOfWeek;

    @Column(name = "schedule_days", length = 120)
    private String scheduleDays;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;

    @Column(name = "max_participants", nullable = false)
    private Integer maxParticipants;

    @Column(name = "recurrence_interval_weeks", nullable = false)
    private Integer recurrenceIntervalWeeks = 1;

    @Column(name = "repeat_until")
    private LocalDate repeatUntil;

    @Column(nullable = false)
    private boolean active;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trainer_id", nullable = false)
    private TrainerProfile trainer;

    public TrainingClass() {
    }

    public TrainingClass(String name, String description, TrainingType trainingType, DayOfWeek dayOfWeek,
                         String scheduleDays, LocalTime startTime, Integer durationMinutes,
                         Integer maxParticipants, Integer recurrenceIntervalWeeks, LocalDate repeatUntil,
                         boolean active, TrainerProfile trainer) {
        this.name = name;
        this.description = description;
        this.trainingType = trainingType;
        this.dayOfWeek = dayOfWeek;
        this.scheduleDays = scheduleDays;
        this.startTime = startTime;
        this.durationMinutes = durationMinutes;
        this.maxParticipants = maxParticipants;
        this.recurrenceIntervalWeeks = recurrenceIntervalWeeks == null ? 1 : recurrenceIntervalWeeks;
        this.repeatUntil = repeatUntil;
        this.active = active;
        this.trainer = trainer;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public TrainingType getTrainingType() { return trainingType; }
    public void setTrainingType(TrainingType trainingType) { this.trainingType = trainingType; }
    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(DayOfWeek dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    public String getScheduleDays() { return scheduleDays; }
    public void setScheduleDays(String scheduleDays) { this.scheduleDays = scheduleDays; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public Integer getMaxParticipants() { return maxParticipants; }
    public void setMaxParticipants(Integer maxParticipants) { this.maxParticipants = maxParticipants; }
    public Integer getRecurrenceIntervalWeeks() { return recurrenceIntervalWeeks; }
    public void setRecurrenceIntervalWeeks(Integer recurrenceIntervalWeeks) { this.recurrenceIntervalWeeks = recurrenceIntervalWeeks; }
    public LocalDate getRepeatUntil() { return repeatUntil; }
    public void setRepeatUntil(LocalDate repeatUntil) { this.repeatUntil = repeatUntil; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public TrainerProfile getTrainer() { return trainer; }
    public void setTrainer(TrainerProfile trainer) { this.trainer = trainer; }

    public Set<DayOfWeek> getScheduleDaySet() {
        if (scheduleDays == null || scheduleDays.isBlank()) return Set.of(dayOfWeek);
        Set<DayOfWeek> result = new LinkedHashSet<>();
        for (String value : scheduleDays.split(",")) {
            try { result.add(DayOfWeek.valueOf(value.trim())); } catch (IllegalArgumentException ignored) { }
        }
        if (result.isEmpty() && dayOfWeek != null) result.add(dayOfWeek);
        return result;
    }

    public List<DayOfWeek> getScheduleDaysList() {
        return getScheduleDaySet().stream().toList();
    }

    public void setScheduleDays(Set<DayOfWeek> days) {
        Set<DayOfWeek> normalized = days == null ? Set.of() : new LinkedHashSet<>(days);
        if (!normalized.isEmpty()) this.dayOfWeek = normalized.iterator().next();
        this.scheduleDays = normalized.stream().map(Enum::name).reduce((a, b) -> a + "," + b).orElse(null);
    }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String id, createdBy, lastModifiedBy, name, description, scheduleDays;
        private TrainingType trainingType;
        private DayOfWeek dayOfWeek;
        private LocalTime startTime;
        private Integer durationMinutes, maxParticipants, recurrenceIntervalWeeks = 1;
        private LocalDate repeatUntil;
        private boolean active;
        private TrainerProfile trainer;
        private LocalDateTime createdDate, lastModifiedDate;

        public Builder id(String value) { id = value; return this; }
        public Builder createdDate(LocalDateTime value) { createdDate = value; return this; }
        public Builder lastModifiedDate(LocalDateTime value) { lastModifiedDate = value; return this; }
        public Builder createdBy(String value) { createdBy = value; return this; }
        public Builder lastModifiedBy(String value) { lastModifiedBy = value; return this; }
        public Builder name(String value) { name = value; return this; }
        public Builder description(String value) { description = value; return this; }
        public Builder trainingType(TrainingType value) { trainingType = value; return this; }
        public Builder dayOfWeek(DayOfWeek value) { dayOfWeek = value; return this; }
        public Builder scheduleDays(Set<DayOfWeek> value) { scheduleDays = value == null ? null : value.stream().map(Enum::name).reduce((a, b) -> a + "," + b).orElse(null); return this; }
        public Builder startTime(LocalTime value) { startTime = value; return this; }
        public Builder durationMinutes(Integer value) { durationMinutes = value; return this; }
        public Builder maxParticipants(Integer value) { maxParticipants = value; return this; }
        public Builder recurrenceIntervalWeeks(Integer value) { recurrenceIntervalWeeks = value; return this; }
        public Builder repeatUntil(LocalDate value) { repeatUntil = value; return this; }
        public Builder active(boolean value) { active = value; return this; }
        public Builder trainer(TrainerProfile value) { trainer = value; return this; }

        public TrainingClass build() {
            TrainingClass result = new TrainingClass(name, description, trainingType, dayOfWeek, scheduleDays,
                    startTime, durationMinutes, maxParticipants, recurrenceIntervalWeeks, repeatUntil, active, trainer);
            result.setId(id);
            result.setCreatedDate(createdDate);
            result.setLastModifiedDate(lastModifiedDate);
            result.setCreatedBy(createdBy);
            result.setLastModifiedBy(lastModifiedBy);
            return result;
        }
    }
}
