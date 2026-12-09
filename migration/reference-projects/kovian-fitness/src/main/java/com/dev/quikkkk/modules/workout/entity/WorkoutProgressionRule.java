package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.workout.enums.ProgressionStrategy;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "workout_progression_rules", uniqueConstraints = {
        @UniqueConstraint(name = "uk_wpr_exercise_week", columnNames = {"workout_plan_exercise_id", "week_number"})
}, indexes = {
        @Index(name = "idx_wpr_exercise_week", columnList = "workout_plan_exercise_id,week_number")
})
public class WorkoutProgressionRule extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workout_plan_exercise_id", nullable = false)
    private WorkoutPlanExercise workoutPlanExercise;

    @Column(name = "week_number", nullable = false)
    private Integer weekNumber;

    @Column(name = "target_load_kg", precision = 8, scale = 2)
    private BigDecimal targetLoadKg;

    @Column(name = "min_reps")
    private Integer minReps;

    @Column(name = "max_reps")
    private Integer maxReps;

    @Column(name = "target_rpe", precision = 3, scale = 1)
    private BigDecimal targetRpe;

    @Column(name = "target_rir")
    private Integer targetRir;

    @Column(name = "progression_value", precision = 8, scale = 2)
    private BigDecimal progressionValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "progression_strategy", nullable = false, length = 30)
    private ProgressionStrategy progressionStrategy = ProgressionStrategy.NONE;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    public WorkoutProgressionRule() { super(); }
    public WorkoutPlanExercise getWorkoutPlanExercise() { return workoutPlanExercise; }
    public void setWorkoutPlanExercise(WorkoutPlanExercise value) { workoutPlanExercise = value; }
    public Integer getWeekNumber() { return weekNumber; }
    public void setWeekNumber(Integer value) { weekNumber = value; }
    public BigDecimal getTargetLoadKg() { return targetLoadKg; }
    public void setTargetLoadKg(BigDecimal value) { targetLoadKg = value; }
    public Integer getMinReps() { return minReps; }
    public void setMinReps(Integer value) { minReps = value; }
    public Integer getMaxReps() { return maxReps; }
    public void setMaxReps(Integer value) { maxReps = value; }
    public BigDecimal getTargetRpe() { return targetRpe; }
    public void setTargetRpe(BigDecimal value) { targetRpe = value; }
    public Integer getTargetRir() { return targetRir; }
    public void setTargetRir(Integer value) { targetRir = value; }
    public BigDecimal getProgressionValue() { return progressionValue; }
    public void setProgressionValue(BigDecimal value) { progressionValue = value; }
    public ProgressionStrategy getProgressionStrategy() { return progressionStrategy; }
    public void setProgressionStrategy(ProgressionStrategy value) { progressionStrategy = value == null ? ProgressionStrategy.NONE : value; }
    public String getNotes() { return notes; }
    public void setNotes(String value) { notes = value; }
}
