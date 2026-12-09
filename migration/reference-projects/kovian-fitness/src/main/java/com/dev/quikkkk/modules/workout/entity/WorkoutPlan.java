package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import com.dev.quikkkk.modules.workout.enums.DifficultyLevel;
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

@Entity
@Table(name = "workout_plans", indexes = {
        @Index(name = "idx_workout_trainer", columnList = "trainer_id"),
        @Index(name = "idx_workout_difficulty", columnList = "difficulty_level"),
        @Index(name = "idx_workout_active", columnList = "active"),
        @Index(name = "idx_workout_template_trainer", columnList = "trainer_id, is_template")
})
public class WorkoutPlan extends BaseEntity {
    @Column(name = "name", nullable = false, length = 200)
    private String name;
    @Column(name = "description", columnDefinition = "TEXT")
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty_level", nullable = false)
    private DifficultyLevel difficultyLevel;
    @Column(name = "duration_weeks")
    private Integer durationWeeks;
    @Column(name = "sessions_per_week")
    private Integer sessionsPerWeek;
    @Column(name = "active", nullable = false)
    private boolean active;
    @Column(name = "is_template", nullable = false)
    private boolean template;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trainer_id", nullable = false)
    private TrainerProfile trainer;
    @OneToMany(mappedBy = "workoutPlan", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<WorkoutPlanExercise> exercises = new HashSet<>();
    @OneToMany(mappedBy = "workoutPlan")
    private Set<ClientWorkoutPlan> clientAssignments = new HashSet<>();

    public WorkoutPlan() { super(); }

    public WorkoutPlan(String name, String description, DifficultyLevel difficultyLevel, Integer durationWeeks,
                       Integer sessionsPerWeek, boolean active, boolean template, TrainerProfile trainer,
                       Set<WorkoutPlanExercise> exercises, Set<ClientWorkoutPlan> clientAssignments) {
        super();
        this.name = name; this.description = description; this.difficultyLevel = difficultyLevel;
        this.durationWeeks = durationWeeks; this.sessionsPerWeek = sessionsPerWeek; this.active = active;
        this.template = template; this.trainer = trainer;
        this.exercises = exercises == null ? new HashSet<>() : exercises;
        this.clientAssignments = clientAssignments == null ? new HashSet<>() : clientAssignments;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public DifficultyLevel getDifficultyLevel() { return difficultyLevel; }
    public void setDifficultyLevel(DifficultyLevel difficultyLevel) { this.difficultyLevel = difficultyLevel; }
    public Integer getDurationWeeks() { return durationWeeks; }
    public void setDurationWeeks(Integer durationWeeks) { this.durationWeeks = durationWeeks; }
    public Integer getSessionsPerWeek() { return sessionsPerWeek; }
    public void setSessionsPerWeek(Integer sessionsPerWeek) { this.sessionsPerWeek = sessionsPerWeek; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isTemplate() { return template; }
    public void setTemplate(boolean template) { this.template = template; }
    public TrainerProfile getTrainer() { return trainer; }
    public void setTrainer(TrainerProfile trainer) { this.trainer = trainer; }
    public Set<WorkoutPlanExercise> getExercises() { return exercises; }
    public void setExercises(Set<WorkoutPlanExercise> exercises) { this.exercises = exercises; }
    public Set<ClientWorkoutPlan> getClientAssignments() { return clientAssignments; }
    public void setClientAssignments(Set<ClientWorkoutPlan> clientAssignments) { this.clientAssignments = clientAssignments; }

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private String id, createdBy, lastModifiedBy;
        private LocalDateTime createdDate, lastModifiedDate;
        private String name;
        private String description;
        private DifficultyLevel difficultyLevel;
        private Integer durationWeeks;
        private Integer sessionsPerWeek;
        private boolean active;
        private boolean template;
        private TrainerProfile trainer;
        private Set<WorkoutPlanExercise> exercises = new HashSet<>();
        private Set<ClientWorkoutPlan> clientAssignments = new HashSet<>();
        public Builder id(String value) { id = value; return this; }
        public Builder createdDate(LocalDateTime value) { createdDate = value; return this; }
        public Builder lastModifiedDate(LocalDateTime value) { lastModifiedDate = value; return this; }
        public Builder createdBy(String value) { createdBy = value; return this; }
        public Builder lastModifiedBy(String value) { lastModifiedBy = value; return this; }
        public Builder name(String value) { name = value; return this; }
        public Builder description(String value) { description = value; return this; }
        public Builder difficultyLevel(DifficultyLevel value) { difficultyLevel = value; return this; }
        public Builder durationWeeks(Integer value) { durationWeeks = value; return this; }
        public Builder sessionsPerWeek(Integer value) { sessionsPerWeek = value; return this; }
        public Builder active(boolean value) { active = value; return this; }
        public Builder template(boolean value) { template = value; return this; }
        public Builder trainer(TrainerProfile value) { trainer = value; return this; }
        public Builder exercises(Set<WorkoutPlanExercise> value) { exercises = value; return this; }
        public Builder clientAssignments(Set<ClientWorkoutPlan> value) { clientAssignments = value; return this; }
        public WorkoutPlan build() {
            WorkoutPlan result = new WorkoutPlan(name, description, difficultyLevel, durationWeeks, sessionsPerWeek, active, template, trainer, exercises, clientAssignments);
            result.setId(id); result.setCreatedDate(createdDate); result.setLastModifiedDate(lastModifiedDate);
            result.setCreatedBy(createdBy); result.setLastModifiedBy(lastModifiedBy);
            return result;
        }
    }
}
