package com.dev.quikkkk.modules.assessment.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name="fitness_assessments",indexes={@Index(name="idx_fitness_assessment_client_date_id",columnList="client_id,assessment_date,id"),@Index(name="idx_fitness_assessment_type_date",columnList="assessment_type,assessment_date")})
public class FitnessAssessment extends BaseEntity {
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="client_id",nullable=false) private ClientProfile client;
 @Column(name="assessment_date",nullable=false) private LocalDateTime assessmentDate;
 @Column(name="assessment_type",nullable=false,length=40) private String assessmentType; @Column(name="protocol_name",length=120) private String protocolName;
 @Column(name="height_cm") private Double heightCm; @Column(name="weight_kg") private Double weightKg; @Column(name="body_fat_percentage") private Double bodyFatPercentage; @Column(name="muscle_mass_kg") private Double muscleMassKg;
 @Column(name="flexibility_score") private Double flexibilityScore; @Column(name="resistance_score") private Double resistanceScore; @Column(name="strength_score") private Double strengthScore;
 @Column(name="posture_notes",columnDefinition="TEXT") private String postureNotes; @Column(name="posture_front_notes",columnDefinition="TEXT") private String postureFrontNotes; @Column(name="posture_side_notes",columnDefinition="TEXT") private String postureSideNotes; @Column(name="posture_back_notes",columnDefinition="TEXT") private String postureBackNotes;
 @Column(name="neuromotor_test_name",length=120) private String neuromotorTestName; @Column(name="neuromotor_result") private Double neuromotorResult; @Column(name="neuromotor_notes",columnDefinition="TEXT") private String neuromotorNotes;
 @Column(name="anamnesis_notes",columnDefinition="TEXT") private String anamnesisNotes; @Column(name="parq_cleared",nullable=false) private boolean parqCleared;
 @Column(name="notes",columnDefinition="TEXT") private String notes;
 public FitnessAssessment(){super();}
 public ClientProfile getClient(){return client;} public void setClient(ClientProfile v){client=v;} public LocalDateTime getAssessmentDate(){return assessmentDate;} public void setAssessmentDate(LocalDateTime v){assessmentDate=v;} public String getAssessmentType(){return assessmentType;} public void setAssessmentType(String v){assessmentType=v;} public String getProtocolName(){return protocolName;} public void setProtocolName(String v){protocolName=v;}
 public Double getHeightCm(){return heightCm;} public void setHeightCm(Double v){heightCm=v;} public Double getWeightKg(){return weightKg;} public void setWeightKg(Double v){weightKg=v;} public Double getBodyFatPercentage(){return bodyFatPercentage;} public void setBodyFatPercentage(Double v){bodyFatPercentage=v;} public Double getMuscleMassKg(){return muscleMassKg;} public void setMuscleMassKg(Double v){muscleMassKg=v;}
 public Double getFlexibilityScore(){return flexibilityScore;} public void setFlexibilityScore(Double v){flexibilityScore=v;} public Double getResistanceScore(){return resistanceScore;} public void setResistanceScore(Double v){resistanceScore=v;} public Double getStrengthScore(){return strengthScore;} public void setStrengthScore(Double v){strengthScore=v;}
 public String getPostureNotes(){return postureNotes;} public void setPostureNotes(String v){postureNotes=v;} public String getPostureFrontNotes(){return postureFrontNotes;} public void setPostureFrontNotes(String v){postureFrontNotes=v;} public String getPostureSideNotes(){return postureSideNotes;} public void setPostureSideNotes(String v){postureSideNotes=v;} public String getPostureBackNotes(){return postureBackNotes;} public void setPostureBackNotes(String v){postureBackNotes=v;}
 public String getNeuromotorTestName(){return neuromotorTestName;} public void setNeuromotorTestName(String v){neuromotorTestName=v;} public Double getNeuromotorResult(){return neuromotorResult;} public void setNeuromotorResult(Double v){neuromotorResult=v;} public String getNeuromotorNotes(){return neuromotorNotes;} public void setNeuromotorNotes(String v){neuromotorNotes=v;}
 public String getAnamnesisNotes(){return anamnesisNotes;} public void setAnamnesisNotes(String v){anamnesisNotes=v;} public boolean isParqCleared(){return parqCleared;} public void setParqCleared(boolean v){parqCleared=v;} public String getNotes(){return notes;} public void setNotes(String v){notes=v;}
}
