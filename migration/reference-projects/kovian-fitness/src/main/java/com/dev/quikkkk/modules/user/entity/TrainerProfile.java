package com.dev.quikkkk.modules.user.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.review.entity.TrainerReview;
import com.dev.quikkkk.modules.workout.entity.TrainingSession;
import com.dev.quikkkk.modules.workout.entity.WorkoutPlan;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name="trainer_profiles", indexes={@Index(name="idx_trainer_user",columnList="user_id",unique=true),@Index(name="idx_trainer_active",columnList="active"),@Index(name="idx_trainer_names",columnList="last_name, first_name"),@Index(name="idx_trainer_experience",columnList="experience_years")})
public class TrainerProfile extends BaseEntity {
    @Column(name="first_name") private String firstname;
    @Column(name="last_name") private String lastname;
    @ManyToMany @JoinTable(name="trainer_specialization",joinColumns=@JoinColumn(name="trainer_id"),inverseJoinColumns=@JoinColumn(name="specialization_id"),indexes={@Index(name="idx_trainer_spec_trainer",columnList="trainer_id"),@Index(name="idx_trainer_spec_spec",columnList="specialization_id")}) private Set<Specialization> specialization=new HashSet<>();
    @Column(name="experience_years") private Integer experienceYears;
    @Column(name="description") private String description;
    @Column(name="cref",length=40) private String cref;
    @Column(name="cref_state",length=2) private String crefState;
    @Column(name="professional_bio",length=255) private String professionalBio;
    @Column(name="professional_city",length=120) private String professionalCity;
    @Column(name="profile_photo_url",length=1000) private String profilePhotoUrl;
    @Column(name="cover_photo_url",length=1000) private String coverPhotoUrl;
    @Column(name="public_headline",length=180) private String publicHeadline;
    @Column(name="public_cta_label",length=80) private String publicCtaLabel;
    @Column(name="public_cta_url",length=500) private String publicCtaUrl;
    @Column(name="active",nullable=false) private boolean active;
    @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false,unique=true) private User user;
    @OneToMany(mappedBy="trainer",fetch=FetchType.LAZY) private Set<TrainingSession> trainingSessions=new HashSet<>();
    @OneToMany(mappedBy="trainer",cascade=CascadeType.ALL,orphanRemoval=true) private Set<WorkoutPlan> workoutPlans=new HashSet<>();
    @OneToMany(mappedBy="trainer") private Set<TrainerReview> trainerReviews=new HashSet<>();
    public TrainerProfile(){super();}
    public TrainerProfile(String id,LocalDateTime createdDate,LocalDateTime lastModifiedDate,String createdBy,String lastModifiedBy,String firstname,String lastname,Set<Specialization> specialization,Integer experienceYears,String description,boolean active,User user,Set<TrainingSession> trainingSessions,Set<WorkoutPlan> workoutPlans,Set<TrainerReview> trainerReviews){super(id,createdDate,lastModifiedDate,createdBy,lastModifiedBy);this.firstname=firstname;this.lastname=lastname;this.specialization=specialization==null?new HashSet<>():specialization;this.experienceYears=experienceYears;this.description=description;this.active=active;this.user=user;this.trainingSessions=trainingSessions==null?new HashSet<>():trainingSessions;this.workoutPlans=workoutPlans==null?new HashSet<>():workoutPlans;this.trainerReviews=trainerReviews==null?new HashSet<>():trainerReviews;}
    public String getFirstname(){return firstname;} public void setFirstname(String v){firstname=v;} public String getLastname(){return lastname;} public void setLastname(String v){lastname=v;} public Set<Specialization> getSpecialization(){return specialization;} public void setSpecialization(Set<Specialization> v){specialization=v;} public Integer getExperienceYears(){return experienceYears;} public void setExperienceYears(Integer v){experienceYears=v;} public String getDescription(){return description;} public void setDescription(String v){description=v;} public String getCref(){return cref;} public void setCref(String v){cref=v;} public String getCrefState(){return crefState;} public void setCrefState(String v){crefState=v;} public String getProfessionalBio(){return professionalBio;} public void setProfessionalBio(String v){professionalBio=v;} public String getProfessionalCity(){return professionalCity;} public void setProfessionalCity(String v){professionalCity=v;} public String getProfilePhotoUrl(){return profilePhotoUrl;} public void setProfilePhotoUrl(String v){profilePhotoUrl=v;} public String getCoverPhotoUrl(){return coverPhotoUrl;} public void setCoverPhotoUrl(String v){coverPhotoUrl=v;} public String getPublicHeadline(){return publicHeadline;} public void setPublicHeadline(String v){publicHeadline=v;} public String getPublicCtaLabel(){return publicCtaLabel;} public void setPublicCtaLabel(String v){publicCtaLabel=v;} public String getPublicCtaUrl(){return publicCtaUrl;} public void setPublicCtaUrl(String v){publicCtaUrl=v;} public boolean isActive(){return active;} public void setActive(boolean v){active=v;} public User getUser(){return user;} public void setUser(User v){user=v;} public Set<TrainingSession> getTrainingSessions(){return trainingSessions;} public void setTrainingSessions(Set<TrainingSession> v){trainingSessions=v;} public Set<WorkoutPlan> getWorkoutPlans(){return workoutPlans;} public void setWorkoutPlans(Set<WorkoutPlan> v){workoutPlans=v;} public Set<TrainerReview> getTrainerReviews(){return trainerReviews;} public void setTrainerReviews(Set<TrainerReview> v){trainerReviews=v;}
    public void clearPersonalData(){firstname=null;lastname=null;description=null;specialization.clear();experienceYears=null;cref=null;crefState=null;professionalBio=null;professionalCity=null;profilePhotoUrl=null;coverPhotoUrl=null;publicHeadline=null;publicCtaLabel=null;publicCtaUrl=null;}
    public static Builder builder(){return new Builder();}
    public static class Builder {private String id;private LocalDateTime createdDate,lastModifiedDate;private String createdBy,lastModifiedBy,firstname,lastname,description;private Set<Specialization> specialization=new HashSet<>();private Integer experienceYears;private boolean active;private User user;private Set<TrainingSession> trainingSessions=new HashSet<>();private Set<WorkoutPlan> workoutPlans=new HashSet<>();private Set<TrainerReview> trainerReviews=new HashSet<>();public Builder id(String v){id=v;return this;}public Builder createdDate(LocalDateTime v){createdDate=v;return this;}public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}public Builder createdBy(String v){createdBy=v;return this;}public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}public Builder firstname(String v){firstname=v;return this;}public Builder lastname(String v){lastname=v;return this;}public Builder specialization(Set<Specialization> v){specialization=v;return this;}public Builder experienceYears(Integer v){experienceYears=v;return this;}public Builder description(String v){description=v;return this;}public Builder active(boolean v){active=v;return this;}public Builder user(User v){user=v;return this;}public Builder trainingSessions(Set<TrainingSession> v){trainingSessions=v;return this;}public Builder workoutPlans(Set<WorkoutPlan> v){workoutPlans=v;return this;}public Builder trainerReviews(Set<TrainerReview> v){trainerReviews=v;return this;}public TrainerProfile build(){return new TrainerProfile(id,createdDate,lastModifiedDate,createdBy,lastModifiedBy,firstname,lastname,specialization,experienceYears,description,active,user,trainingSessions,workoutPlans,trainerReviews);}}
}
