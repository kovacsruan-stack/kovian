package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.workout.enums.ProgressionStrategy;
import com.dev.quikkkk.modules.workout.enums.TrainingTechnique;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "workout_plan_exercises", indexes = {
        @Index(name = "idx_wpe_plan", columnList = "workout_plan_id"),
        @Index(name = "idx_wpe_exercise", columnList = "exercise_id"),
        @Index(name = "idx_wpe_day", columnList = "day_number"),
        @Index(name = "idx_wpe_plan_day_order", columnList = "workout_plan_id,day_number,order_index"),
        @Index(name = "idx_wpe_structure_node", columnList = "structure_node_id"),
        @Index(name = "idx_wpe_progression_strategy", columnList = "progression_strategy")
})
public class WorkoutPlanExercise extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "workout_plan_id", nullable = false) private WorkoutPlan workoutPlan;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "exercise_id", nullable = false) private Exercise exercise;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "structure_node_id") private WorkoutPlanNode structureNode;
    @Column(name = "day_number", nullable = false) private Integer dayNumber;
    @Column(name = "order_index", nullable = false) private Integer orderIndex;
    @Column(name = "sets") private Integer sets;
    @Column(name = "reps") private Integer reps;
    @Column(name = "min_reps") private Integer minReps;
    @Column(name = "max_reps") private Integer maxReps;
    @Column(name = "duration_seconds") private Integer durationSeconds;
    @Column(name = "rest_seconds") private Integer restSeconds;
    @Column(name = "target_load_kg", precision = 8, scale = 2) private BigDecimal targetLoadKg;
    @Column(name = "target_rpe", precision = 3, scale = 1) private BigDecimal targetRpe;
    @Column(name = "target_rir") private Integer targetRir;
    @Column(name = "progression_value", precision = 8, scale = 2) private BigDecimal progressionValue;
    @Enumerated(EnumType.STRING) @Column(name = "progression_strategy", nullable = false, length = 30) private ProgressionStrategy progressionStrategy = ProgressionStrategy.NONE;
    @Column(name = "tempo", length = 20) private String tempo;
    @Enumerated(EnumType.STRING) @Column(name = "technique", nullable = false, length = 40) private TrainingTechnique technique = TrainingTechnique.NONE;
    @Column(name = "notes", columnDefinition = "TEXT") private String notes;

    public WorkoutPlanExercise() { super(); }
    public WorkoutPlanExercise(WorkoutPlan workoutPlan, Exercise exercise, Integer dayNumber, Integer orderIndex, Integer sets, Integer reps, Integer durationSeconds, Integer restSeconds, BigDecimal targetLoadKg, BigDecimal targetRpe, Integer targetRir, String tempo, TrainingTechnique technique, String notes) {
        super(); this.workoutPlan=workoutPlan; this.exercise=exercise; this.dayNumber=dayNumber; this.orderIndex=orderIndex; this.sets=sets; this.reps=reps; this.durationSeconds=durationSeconds; this.restSeconds=restSeconds; this.targetLoadKg=targetLoadKg; this.targetRpe=targetRpe; this.targetRir=targetRir; this.tempo=tempo; this.technique=technique==null?TrainingTechnique.NONE:technique; this.notes=notes;
    }
    public WorkoutPlan getWorkoutPlan(){return workoutPlan;} public void setWorkoutPlan(WorkoutPlan v){workoutPlan=v;}
    public Exercise getExercise(){return exercise;} public void setExercise(Exercise v){exercise=v;}
    public WorkoutPlanNode getStructureNode(){return structureNode;} public void setStructureNode(WorkoutPlanNode v){structureNode=v;}
    public Integer getDayNumber(){return dayNumber;} public void setDayNumber(Integer v){dayNumber=v;}
    public Integer getOrderIndex(){return orderIndex;} public void setOrderIndex(Integer v){orderIndex=v;}
    public Integer getSets(){return sets;} public void setSets(Integer v){sets=v;}
    public Integer getReps(){return reps;} public void setReps(Integer v){reps=v;}
    public Integer getMinReps(){return minReps;} public void setMinReps(Integer v){minReps=v;}
    public Integer getMaxReps(){return maxReps;} public void setMaxReps(Integer v){maxReps=v;}
    public Integer getDurationSeconds(){return durationSeconds;} public void setDurationSeconds(Integer v){durationSeconds=v;}
    public Integer getRestSeconds(){return restSeconds;} public void setRestSeconds(Integer v){restSeconds=v;}
    public BigDecimal getTargetLoadKg(){return targetLoadKg;} public void setTargetLoadKg(BigDecimal v){targetLoadKg=v;}
    public BigDecimal getTargetRpe(){return targetRpe;} public void setTargetRpe(BigDecimal v){targetRpe=v;}
    public Integer getTargetRir(){return targetRir;} public void setTargetRir(Integer v){targetRir=v;}
    public BigDecimal getProgressionValue(){return progressionValue;} public void setProgressionValue(BigDecimal v){progressionValue=v;}
    public ProgressionStrategy getProgressionStrategy(){return progressionStrategy;} public void setProgressionStrategy(ProgressionStrategy v){progressionStrategy=v==null?ProgressionStrategy.NONE:v;}
    public String getTempo(){return tempo;} public void setTempo(String v){tempo=v;}
    public TrainingTechnique getTechnique(){return technique;} public void setTechnique(TrainingTechnique v){technique=v==null?TrainingTechnique.NONE:v;}
    public String getNotes(){return notes;} public void setNotes(String v){notes=v;}

    public static Builder builder(){return new Builder();}
    public static class Builder {
        private WorkoutPlan workoutPlan; private Exercise exercise; private WorkoutPlanNode structureNode; private Integer dayNumber,orderIndex,sets,reps,minReps,maxReps,durationSeconds,restSeconds,targetRir; private BigDecimal targetLoadKg,targetRpe,progressionValue; private ProgressionStrategy progressionStrategy=ProgressionStrategy.NONE; private String tempo,notes; private TrainingTechnique technique=TrainingTechnique.NONE; private String id,createdBy,lastModifiedBy; private LocalDateTime createdDate,lastModifiedDate;
        public Builder workoutPlan(WorkoutPlan v){workoutPlan=v;return this;} public Builder exercise(Exercise v){exercise=v;return this;} public Builder structureNode(WorkoutPlanNode v){structureNode=v;return this;} public Builder dayNumber(Integer v){dayNumber=v;return this;} public Builder orderIndex(Integer v){orderIndex=v;return this;} public Builder sets(Integer v){sets=v;return this;} public Builder reps(Integer v){reps=v;return this;} public Builder minReps(Integer v){minReps=v;return this;} public Builder maxReps(Integer v){maxReps=v;return this;} public Builder durationSeconds(Integer v){durationSeconds=v;return this;} public Builder restSeconds(Integer v){restSeconds=v;return this;} public Builder targetLoadKg(BigDecimal v){targetLoadKg=v;return this;} public Builder targetRpe(BigDecimal v){targetRpe=v;return this;} public Builder targetRir(Integer v){targetRir=v;return this;} public Builder progressionValue(BigDecimal v){progressionValue=v;return this;} public Builder progressionStrategy(ProgressionStrategy v){progressionStrategy=v;return this;} public Builder tempo(String v){tempo=v;return this;} public Builder technique(TrainingTechnique v){technique=v;return this;} public Builder notes(String v){notes=v;return this;} public Builder id(String v){id=v;return this;} public Builder createdDate(LocalDateTime v){createdDate=v;return this;} public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;} public Builder createdBy(String v){createdBy=v;return this;} public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public WorkoutPlanExercise build(){WorkoutPlanExercise r=new WorkoutPlanExercise(workoutPlan,exercise,dayNumber,orderIndex,sets,reps,durationSeconds,restSeconds,targetLoadKg,targetRpe,targetRir,tempo,technique,notes);r.setStructureNode(structureNode);r.setMinReps(minReps);r.setMaxReps(maxReps);r.setProgressionValue(progressionValue);r.setProgressionStrategy(progressionStrategy);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}
    }
}
