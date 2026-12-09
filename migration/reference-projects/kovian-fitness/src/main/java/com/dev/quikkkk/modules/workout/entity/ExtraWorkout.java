package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="extra_workouts", indexes={@Index(name="idx_extra_workout_client_status",columnList="client_id,status,available_until"),@Index(name="idx_extra_workout_trainer_date",columnList="trainer_id,created_date")})
public class ExtraWorkout extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="client_id",nullable=false) private ClientProfile client;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="trainer_id",nullable=false) private TrainerProfile trainer;
    @Column(nullable=false,length=160) private String title;
    @Column(columnDefinition="TEXT") private String description;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="workout_plan_id") private WorkoutPlan workoutPlan;
    private LocalDateTime availableFrom;
    private LocalDateTime availableUntil;
    @Column(nullable=false,length=20) private String status="ACTIVE";
    public ExtraWorkout(){super();}
    public ClientProfile getClient(){return client;} public void setClient(ClientProfile v){client=v;} public TrainerProfile getTrainer(){return trainer;} public void setTrainer(TrainerProfile v){trainer=v;}
    public String getTitle(){return title;} public void setTitle(String v){title=v;} public String getDescription(){return description;} public void setDescription(String v){description=v;}
    public WorkoutPlan getWorkoutPlan(){return workoutPlan;} public void setWorkoutPlan(WorkoutPlan v){workoutPlan=v;} public LocalDateTime getAvailableFrom(){return availableFrom;} public void setAvailableFrom(LocalDateTime v){availableFrom=v;} public LocalDateTime getAvailableUntil(){return availableUntil;} public void setAvailableUntil(LocalDateTime v){availableUntil=v;} public String getStatus(){return status;} public void setStatus(String v){status=v;}
}
