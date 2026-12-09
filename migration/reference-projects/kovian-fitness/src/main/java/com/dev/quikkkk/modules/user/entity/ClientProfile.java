package com.dev.quikkkk.modules.user.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.membership.entity.Membership;
import com.dev.quikkkk.modules.membership.entity.Payment;
import com.dev.quikkkk.modules.nutrition.entity.MealPlan;
import com.dev.quikkkk.modules.nutrition.entity.WaterIntake;
import com.dev.quikkkk.modules.progress.entity.BodyMeasurement;
import com.dev.quikkkk.modules.progress.entity.Goal;
import com.dev.quikkkk.modules.progress.entity.PersonalRecord;
import com.dev.quikkkk.modules.progress.entity.ProgressPhoto;
import com.dev.quikkkk.modules.review.entity.TrainerReview;
import com.dev.quikkkk.modules.user.enums.ClientGender;
import com.dev.quikkkk.modules.workout.entity.Attendance;
import com.dev.quikkkk.modules.workout.entity.ClientWorkoutPlan;
import com.dev.quikkkk.modules.workout.entity.SessionWaitlist;
import com.dev.quikkkk.modules.workout.entity.TrainingSession;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "client_profiles", indexes = {
    @Index(name = "idx_client_user", columnList = "user_id", unique = true),
    @Index(name = "idx_client_active", columnList = "active"),
    @Index(name = "idx_client_names", columnList = "last_name, first_name"),
    @Index(name = "idx_client_phone", columnList = "phone"),
    @Index(name = "idx_client_country", columnList = "country_code"),
    @Index(name = "idx_client_group", columnList = "student_group_id")
})
public class ClientProfile extends BaseEntity {
    @Column(name = "first_name") private String firstname;
    @Column(name = "last_name") private String lastname;
    @Column(name = "phone", unique = true) private String phone;
    @Column(name = "birth_date") private LocalDate birthdate;
    @Column(name = "height") private Double height;
    @Column(name = "weight") private Double weight;
    @Column(name = "daily_water_target") private Integer dailyWaterTarget;
    @Column(name = "client_gender") @Enumerated(EnumType.STRING) private ClientGender gender;
    @Column(name = "minor", nullable = false) private boolean minor;
    @Column(name = "country_code", length = 2) private String countryCode;
    @Column(name = "student_group_id", length = 36) private String studentGroupId;
    @Column(name = "guardian_name", length = 160) private String guardianName;
    @Column(name = "guardian_phone", length = 30) private String guardianPhone;
    @Column(name = "guardian_birth_date") private LocalDate guardianBirthdate;
    @Column(name = "active", nullable = false) private boolean active;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false, unique = true) private User user;
    @OneToMany(mappedBy = "client") private List<Membership> memberships;
    @ManyToMany(mappedBy = "clients") private Set<TrainingSession> trainingSessions = new HashSet<>();
    @OneToMany(mappedBy = "client") private Set<Attendance> attendances = new HashSet<>();
    @OneToMany(mappedBy = "client") private Set<Payment> payments = new HashSet<>();
    @OneToMany(mappedBy = "client") private Set<ClientWorkoutPlan> workoutPlans = new HashSet<>();
    @OneToMany(mappedBy = "client") private Set<MealPlan> mealPlans = new HashSet<>();
    @OneToMany(mappedBy = "client") private Set<WaterIntake> waterIntakes = new HashSet<>();
    @OneToMany(mappedBy = "client") private Set<BodyMeasurement> bodyMeasurements = new HashSet<>();
    @OneToMany(mappedBy = "client") private Set<Goal> goals = new HashSet<>();
    @OneToMany(mappedBy = "client") private Set<PersonalRecord> personalRecords = new HashSet<>();
    @OneToMany(mappedBy = "client") private Set<ProgressPhoto> progressPhotos = new HashSet<>();
    @OneToMany(mappedBy = "reviewer") private Set<TrainerReview> trainerReviews = new HashSet<>();
    @OneToMany(mappedBy = "client") private Set<SessionWaitlist> waitlistEntries = new HashSet<>();

    public ClientProfile() { super(); }
    public ClientProfile(String firstname, String lastname, String phone, LocalDate birthdate, Double height, Double weight,
                         Integer dailyWaterTarget, ClientGender gender, boolean minor, String countryCode, String studentGroupId,
                         String guardianName, String guardianPhone, LocalDate guardianBirthdate, boolean active, User user) {
        this.firstname=firstname; this.lastname=lastname; this.phone=phone; this.birthdate=birthdate; this.height=height; this.weight=weight;
        this.dailyWaterTarget=dailyWaterTarget; this.gender=gender; this.minor=minor; this.countryCode=countryCode; this.studentGroupId=studentGroupId;
        this.guardianName=guardianName; this.guardianPhone=guardianPhone; this.guardianBirthdate=guardianBirthdate; this.active=active; this.user=user;
    }
    public String getFirstname(){return firstname;} public void setFirstname(String v){firstname=v;}
    public String getLastname(){return lastname;} public void setLastname(String v){lastname=v;}
    public String getPhone(){return phone;} public void setPhone(String v){phone=v;}
    public LocalDate getBirthdate(){return birthdate;} public void setBirthdate(LocalDate v){birthdate=v;}
    public Double getHeight(){return height;} public void setHeight(Double v){height=v;}
    public Double getWeight(){return weight;} public void setWeight(Double v){weight=v;}
    public Integer getDailyWaterTarget(){return dailyWaterTarget;} public void setDailyWaterTarget(Integer v){dailyWaterTarget=v;}
    public ClientGender getGender(){return gender;} public void setGender(ClientGender v){gender=v;}
    public boolean isMinor(){return minor;} public void setMinor(boolean v){minor=v;}
    public String getCountryCode(){return countryCode;} public void setCountryCode(String v){countryCode=v;}
    public String getStudentGroupId(){return studentGroupId;} public void setStudentGroupId(String v){studentGroupId=v;}
    public String getGuardianName(){return guardianName;} public void setGuardianName(String v){guardianName=v;}
    public String getGuardianPhone(){return guardianPhone;} public void setGuardianPhone(String v){guardianPhone=v;}
    public LocalDate getGuardianBirthdate(){return guardianBirthdate;} public void setGuardianBirthdate(LocalDate v){guardianBirthdate=v;}
    public boolean isActive(){return active;} public void setActive(boolean v){active=v;}
    public User getUser(){return user;} public void setUser(User v){user=v;}
    public List<Membership> getMemberships(){return memberships;}
    public Set<TrainingSession> getTrainingSessions(){return trainingSessions;} public Set<Attendance> getAttendances(){return attendances;}
    public Set<Payment> getPayments(){return payments;} public Set<ClientWorkoutPlan> getWorkoutPlans(){return workoutPlans;}
    public Set<MealPlan> getMealPlans(){return mealPlans;} public Set<WaterIntake> getWaterIntakes(){return waterIntakes;}
    public Set<BodyMeasurement> getBodyMeasurements(){return bodyMeasurements;} public Set<Goal> getGoals(){return goals;}
    public Set<PersonalRecord> getPersonalRecords(){return personalRecords;} public Set<ProgressPhoto> getProgressPhotos(){return progressPhotos;}
    public Set<TrainerReview> getTrainerReviews(){return trainerReviews;} public Set<SessionWaitlist> getWaitlistEntries(){return waitlistEntries;}
    public void clearPersonalData(){firstname=null;lastname=null;phone=null;birthdate=null;height=null;weight=null;dailyWaterTarget=null;gender=null;guardianName=null;guardianPhone=null;guardianBirthdate=null;countryCode=null;studentGroupId=null;}
    public int resolveDailyWaterTarget(){if(dailyWaterTarget!=null&&dailyWaterTarget>0)return dailyWaterTarget;if(weight!=null&&weight>0)return(int)(weight*35);return 2500;}

    public static Builder builder(){return new Builder();}
    public static class Builder {
        private String id,firstname,lastname,phone,countryCode,studentGroupId,guardianName,guardianPhone,createdBy,lastModifiedBy; private LocalDate birthdate,guardianBirthdate;
        private Double height,weight; private Integer dailyWaterTarget; private ClientGender gender; private boolean minor,active; private User user; private LocalDateTime createdDate,lastModifiedDate;
        public Builder id(String v){id=v;return this;} public Builder firstname(String v){firstname=v;return this;} public Builder lastname(String v){lastname=v;return this;} public Builder phone(String v){phone=v;return this;}
        public Builder birthdate(LocalDate v){birthdate=v;return this;} public Builder height(Double v){height=v;return this;} public Builder weight(Double v){weight=v;return this;} public Builder dailyWaterTarget(Integer v){dailyWaterTarget=v;return this;}
        public Builder gender(ClientGender v){gender=v;return this;} public Builder minor(boolean v){minor=v;return this;} public Builder countryCode(String v){countryCode=v;return this;} public Builder studentGroupId(String v){studentGroupId=v;return this;}
        public Builder guardianName(String v){guardianName=v;return this;} public Builder guardianPhone(String v){guardianPhone=v;return this;} public Builder guardianBirthdate(LocalDate v){guardianBirthdate=v;return this;}
        public Builder active(boolean v){active=v;return this;} public Builder user(User v){user=v;return this;} public Builder createdBy(String v){createdBy=v;return this;} public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public Builder createdDate(LocalDateTime v){createdDate=v;return this;} public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}
        public ClientProfile build(){ClientProfile p=new ClientProfile(firstname,lastname,phone,birthdate,height,weight,dailyWaterTarget,gender,minor,countryCode,studentGroupId,guardianName,guardianPhone,guardianBirthdate,active,user);p.setId(id);p.setCreatedBy(createdBy);p.setLastModifiedBy(lastModifiedBy);p.setCreatedDate(createdDate);p.setLastModifiedDate(lastModifiedDate);return p;}
    }
}
