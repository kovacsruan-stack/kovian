package com.dev.quikkkk.modules.management.entity;
import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="professional_student_operational_recommendations")
public class ProfessionalStudentOperationalRecommendation extends BaseEntity {
 @Column(name="client_id",nullable=false,length=36) private String clientId;
 @Column(nullable=false) private int score;
 @Column(nullable=false,length=20) private String priority;
 @Column(nullable=false,length=200) private String title;
 @Column(nullable=false,columnDefinition="TEXT") private String explanation;
 @Column(name="signals_json",nullable=false,columnDefinition="TEXT") private String signalsJson;
 @Column(nullable=false,length=30) private String status="OPEN";
 @Column(name="professional_feedback",length=40) private String professionalFeedback;
 @Column(name="feedback_note",columnDefinition="TEXT") private String feedbackNote;
 @Column(name="acted_at") private LocalDateTime actedAt;
 @Column(name="generated_date",nullable=false) private LocalDateTime generatedDate;
 @Column(name="signal_fingerprint",nullable=false,length=120) private String signalFingerprint;
 @Column(name="score_delta") private Integer scoreDelta;
 @Column(name="previous_score") private Integer previousScore;
 @Column(name="decision_by",length=36) private String decisionBy;
 @Column(name="decision_date") private LocalDateTime decisionDate;
 public ProfessionalStudentOperationalRecommendation(){super();}
 public String getClientId(){return clientId;} public void setClientId(String v){clientId=v;}
 public int getScore(){return score;} public void setScore(int v){score=v;}
 public String getPriority(){return priority;} public void setPriority(String v){priority=v;}
 public String getTitle(){return title;} public void setTitle(String v){title=v;}
 public String getExplanation(){return explanation;} public void setExplanation(String v){explanation=v;}
 public String getSignalsJson(){return signalsJson;} public void setSignalsJson(String v){signalsJson=v;}
 public String getStatus(){return status;} public void setStatus(String v){status=v;}
 public String getProfessionalFeedback(){return professionalFeedback;} public void setProfessionalFeedback(String v){professionalFeedback=v;}
 public String getFeedbackNote(){return feedbackNote;} public void setFeedbackNote(String v){feedbackNote=v;}
 public LocalDateTime getActedAt(){return actedAt;} public void setActedAt(LocalDateTime v){actedAt=v;}
 public LocalDateTime getGeneratedDate(){return generatedDate;} public void setGeneratedDate(LocalDateTime v){generatedDate=v;}
 public String getSignalFingerprint(){return signalFingerprint;} public void setSignalFingerprint(String v){signalFingerprint=v;}
 public Integer getScoreDelta(){return scoreDelta;} public void setScoreDelta(Integer v){scoreDelta=v;}
 public Integer getPreviousScore(){return previousScore;} public void setPreviousScore(Integer v){previousScore=v;}
 public String getDecisionBy(){return decisionBy;} public void setDecisionBy(String v){decisionBy=v;}
 public LocalDateTime getDecisionDate(){return decisionDate;} public void setDecisionDate(LocalDateTime v){decisionDate=v;}
}