package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import jakarta.persistence.*;

@Entity @Table(name="workout_feedbacks",indexes=@Index(name="idx_workout_feedback_client_date_id",columnList="client_id,created_date,id"))
public class WorkoutFeedback extends BaseEntity {
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="client_id",nullable=false) private ClientProfile client;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="workout_plan_id") private WorkoutPlan workoutPlan;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="training_session_id") private TrainingSession trainingSession;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="execution_session_id") private WorkoutExecutionSession executionSession;
 @Column(nullable=false) private int rating;
 private Integer difficulty; private Integer energy;
 @Column(length=1000) private String comment;
 public WorkoutFeedback(){super();}
 public ClientProfile getClient(){return client;} public void setClient(ClientProfile v){client=v;} public WorkoutPlan getWorkoutPlan(){return workoutPlan;} public void setWorkoutPlan(WorkoutPlan v){workoutPlan=v;} public TrainingSession getTrainingSession(){return trainingSession;} public void setTrainingSession(TrainingSession v){trainingSession=v;} public WorkoutExecutionSession getExecutionSession(){return executionSession;} public void setExecutionSession(WorkoutExecutionSession v){executionSession=v;} public int getRating(){return rating;} public void setRating(int v){rating=v;} public Integer getDifficulty(){return difficulty;} public void setDifficulty(Integer v){difficulty=v;} public Integer getEnergy(){return energy;} public void setEnergy(Integer v){energy=v;} public String getComment(){return comment;} public void setComment(String v){comment=v;}
}
