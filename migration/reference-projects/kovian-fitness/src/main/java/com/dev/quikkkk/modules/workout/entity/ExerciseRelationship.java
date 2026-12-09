package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.workout.enums.ExerciseRelationshipType;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name="exercise_relationships", uniqueConstraints=@UniqueConstraint(name="uq_exercise_relationship", columnNames={"source_exercise_id","target_exercise_id","relationship_type"}), indexes={
        @Index(name="idx_exercise_relationship_source",columnList="source_exercise_id,relationship_type"),
        @Index(name="idx_exercise_relationship_target",columnList="target_exercise_id,relationship_type")
})
public class ExerciseRelationship extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="source_exercise_id",nullable=false)
    private Exercise sourceExercise;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="target_exercise_id",nullable=false)
    private Exercise targetExercise;
    @Enumerated(EnumType.STRING) @Column(name="relationship_type",nullable=false,length=30)
    private ExerciseRelationshipType relationshipType;
    @Column(name="compatibility_score",precision=5,scale=2) private BigDecimal compatibilityScore;
    @Column(name="reason",columnDefinition="TEXT") private String reason;
    public Exercise getSourceExercise(){return sourceExercise;} public void setSourceExercise(Exercise v){sourceExercise=v;}
    public Exercise getTargetExercise(){return targetExercise;} public void setTargetExercise(Exercise v){targetExercise=v;}
    public ExerciseRelationshipType getRelationshipType(){return relationshipType;} public void setRelationshipType(ExerciseRelationshipType v){relationshipType=v;}
    public BigDecimal getCompatibilityScore(){return compatibilityScore;} public void setCompatibilityScore(BigDecimal v){compatibilityScore=v;}
    public String getReason(){return reason;} public void setReason(String v){reason=v;}
}
