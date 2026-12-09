package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.OneToOne;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "workout_logs",
        indexes = {
                @Index(name = "idx_wlog_client_plan", columnList = "client_workout_plan_id"),
                @Index(name = "idx_wlog_exercise", columnList = "exercise_id"),
                @Index(name = "idx_wlog_date", columnList = "workout_date DESC"),
        @Index(name = "idx_wlog_plan_exercise", columnList = "workout_plan_exercise_id")
        }
)
public class WorkoutLog extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_workout_plan_id", nullable = false)
    private ClientWorkoutPlan clientWorkoutPlan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_plan_exercise_id")
    private WorkoutPlanExercise workoutPlanExercise;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "execution_session_id")
    private WorkoutExecutionSession executionSession;

    @Column(name = "workout_date", nullable = false)
    private LocalDateTime workoutDate;

    @Column(name = "sets_completed")
    private Integer setsCompleted;

    @Column(name = "reps_completed")
    private Integer repsCompleted;

    @Column(name = "weight_used")
    private Double weightUsed;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "difficulty_rating")
    private Integer difficultyRating;

    @OneToOne(mappedBy = "workoutLog", fetch = FetchType.LAZY)
    private MovementEvidence movementEvidence;

    public WorkoutLog() { super(); }

    public WorkoutLog(ClientWorkoutPlan clientWorkoutPlan, Exercise exercise, LocalDateTime workoutDate,
                      Integer setsCompleted, Integer repsCompleted, Double weightUsed, Integer durationSeconds,
                      String notes, Integer difficultyRating) {
        super(); this.clientWorkoutPlan=clientWorkoutPlan; this.exercise=exercise; this.workoutDate=workoutDate;
        this.setsCompleted=setsCompleted; this.repsCompleted=repsCompleted; this.weightUsed=weightUsed;
        this.durationSeconds=durationSeconds; this.notes=notes; this.difficultyRating=difficultyRating;
    }

    public ClientWorkoutPlan getClientWorkoutPlan(){return clientWorkoutPlan;} public void setClientWorkoutPlan(ClientWorkoutPlan v){clientWorkoutPlan=v;}
    public Exercise getExercise(){return exercise;} public void setExercise(Exercise v){exercise=v;}
    public WorkoutPlanExercise getWorkoutPlanExercise(){return workoutPlanExercise;} public void setWorkoutPlanExercise(WorkoutPlanExercise v){workoutPlanExercise=v;}
    public WorkoutExecutionSession getExecutionSession(){return executionSession;} public void setExecutionSession(WorkoutExecutionSession v){executionSession=v;}
    public LocalDateTime getWorkoutDate(){return workoutDate;} public void setWorkoutDate(LocalDateTime v){workoutDate=v;}
    public Integer getSetsCompleted(){return setsCompleted;} public void setSetsCompleted(Integer v){setsCompleted=v;}
    public Integer getRepsCompleted(){return repsCompleted;} public void setRepsCompleted(Integer v){repsCompleted=v;}
    public Double getWeightUsed(){return weightUsed;} public void setWeightUsed(Double v){weightUsed=v;}
    public Integer getDurationSeconds(){return durationSeconds;} public void setDurationSeconds(Integer v){durationSeconds=v;}
    public String getNotes(){return notes;} public void setNotes(String v){notes=v;}
    public Integer getDifficultyRating(){return difficultyRating;} public void setDifficultyRating(Integer v){difficultyRating=v;}
    public MovementEvidence getMovementEvidence(){return movementEvidence;} public void setMovementEvidence(MovementEvidence v){movementEvidence=v;}

    public static Builder builder(){return new Builder();}
    public static class Builder {
        private ClientWorkoutPlan clientWorkoutPlan; private Exercise exercise; private WorkoutPlanExercise workoutPlanExercise; private LocalDateTime workoutDate;
        private Integer setsCompleted; private Integer repsCompleted; private Double weightUsed; private Integer durationSeconds;
        private String notes; private Integer difficultyRating; private String id; private LocalDateTime createdDate; private LocalDateTime lastModifiedDate; private String createdBy; private String lastModifiedBy;
        public Builder clientWorkoutPlan(ClientWorkoutPlan v){clientWorkoutPlan=v;return this;} public Builder exercise(Exercise v){exercise=v;return this;}
        public Builder workoutDate(LocalDateTime v){workoutDate=v;return this;} public Builder setsCompleted(Integer v){setsCompleted=v;return this;}
        public Builder repsCompleted(Integer v){repsCompleted=v;return this;} public Builder weightUsed(Double v){weightUsed=v;return this;}
        public Builder workoutPlanExercise(WorkoutPlanExercise v){workoutPlanExercise=v;return this;}
        public Builder durationSeconds(Integer v){durationSeconds=v;return this;} public Builder notes(String v){notes=v;return this;}
        public Builder difficultyRating(Integer v){difficultyRating=v;return this;} public Builder id(String v){id=v;return this;}
        public Builder createdDate(LocalDateTime v){createdDate=v;return this;} public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}
        public Builder createdBy(String v){createdBy=v;return this;} public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public WorkoutLog build(){WorkoutLog r=new WorkoutLog(clientWorkoutPlan,exercise,workoutDate,setsCompleted,repsCompleted,weightUsed,durationSeconds,notes,difficultyRating);r.setWorkoutPlanExercise(workoutPlanExercise);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}
    }
}
