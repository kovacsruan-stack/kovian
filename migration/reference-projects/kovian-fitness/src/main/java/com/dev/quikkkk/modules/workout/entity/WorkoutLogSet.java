package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "workout_log_sets", indexes = {
        @Index(name = "idx_wlogset_log_set", columnList = "workout_log_id,set_number"),
        @Index(name = "idx_wlogset_log", columnList = "workout_log_id")
})
public class WorkoutLogSet extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workout_log_id", nullable = false)
    private WorkoutLog workoutLog;

    @Column(name = "set_number", nullable = false)
    private Integer setNumber;

    @Column(name = "reps_completed")
    private Integer repsCompleted;

    @Column(name = "weight_used", precision = 8, scale = 2)
    private BigDecimal weightUsed;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    @Column(name = "rpe", precision = 3, scale = 1)
    private BigDecimal rpe;

    @Column(name = "rir")
    private Integer rir;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    public WorkoutLogSet() { super(); }

    public WorkoutLog getWorkoutLog() { return workoutLog; }
    public void setWorkoutLog(WorkoutLog workoutLog) { this.workoutLog = workoutLog; }
    public Integer getSetNumber() { return setNumber; }
    public void setSetNumber(Integer setNumber) { this.setNumber = setNumber; }
    public Integer getRepsCompleted() { return repsCompleted; }
    public void setRepsCompleted(Integer repsCompleted) { this.repsCompleted = repsCompleted; }
    public BigDecimal getWeightUsed() { return weightUsed; }
    public void setWeightUsed(BigDecimal weightUsed) { this.weightUsed = weightUsed; }
    public Integer getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(Integer durationSeconds) { this.durationSeconds = durationSeconds; }
    public BigDecimal getRpe() { return rpe; }
    public void setRpe(BigDecimal rpe) { this.rpe = rpe; }
    public Integer getRir() { return rir; }
    public void setRir(Integer rir) { this.rir = rir; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
