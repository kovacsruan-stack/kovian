package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.progress.entity.PersonalRecord;
import com.dev.quikkkk.modules.workout.enums.ExerciseCategory;
import com.dev.quikkkk.modules.workout.enums.MuscleGroup;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "exercises", indexes = {
        @Index(name = "idx_exercise_category", columnList = "category"),
        @Index(name = "idx_exercise_muscle", columnList = "primary_muscle_group"),
        @Index(name = "idx_exercise_active", columnList = "active")
})
public class Exercise extends BaseEntity {
    @Column(name = "name", nullable = false, length = 200) private String name;
    @Column(name = "original_name", length = 200) private String originalName;
    @Column(name = "description", columnDefinition = "TEXT") private String description;
    @Enumerated(EnumType.STRING) @Column(name = "category", nullable = false) private ExerciseCategory category;
    @Enumerated(EnumType.STRING) @Column(name = "primary_muscle_group", nullable = false) private MuscleGroup primaryMuscleGroup;
    @ElementCollection @CollectionTable(name = "exercise_secondary_muscles", joinColumns = @JoinColumn(name = "exercise_id"))
    @Enumerated(EnumType.STRING) @Column(name = "muscle_group") private Set<MuscleGroup> secondaryMuscleGroups = new HashSet<>();
    @Column(name = "video_url") private String videoUrl;
    @Column(name = "image_url") private String imageUrl;
    @Column(name = "instructions", columnDefinition = "TEXT") private String instructions;
    @Column(name = "external_source", length = 80) private String externalSource;
    @Column(name = "external_id", length = 220) private String externalId;
    @Column(name = "source_license", length = 120) private String sourceLicense;
    @Column(name = "media_type", length = 30) private String mediaType;
    @Column(name = "media_attribution", length = 500) private String mediaAttribution;
    @Column(name = "equipment", length = 120) private String equipment;
    @Column(name = "difficulty", length = 40) private String difficulty;
    @Column(name = "movement_pattern", length = 80) private String movementPattern;
    @Column(name = "exercise_type", length = 60) private String exerciseType;
    @Column(name = "unilateral", nullable = false) private boolean unilateral;
    @Column(name = "contraindications", columnDefinition = "TEXT") private String contraindications;
    @Column(name = "coaching_cues", columnDefinition = "TEXT") private String coachingCues;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "ai_metadata", columnDefinition = "jsonb") private String aiMetadata;
    @Column(name = "active", nullable = false) private boolean active;
    @OneToMany(mappedBy = "exercise") private Set<WorkoutLog> workoutLogs = new HashSet<>();
    @OneToMany(mappedBy = "exercise") private Set<PersonalRecord> personalRecords = new HashSet<>();

    public Exercise() { super(); }
    public Exercise(String name, String description, ExerciseCategory category, MuscleGroup primaryMuscleGroup,
                     Set<MuscleGroup> secondaryMuscleGroups, String videoUrl, String imageUrl,
                     String instructions, boolean active, Set<WorkoutLog> workoutLogs, Set<PersonalRecord> personalRecords) {
        super(); this.name=name; this.description=description; this.category=category; this.primaryMuscleGroup=primaryMuscleGroup;
        this.secondaryMuscleGroups=secondaryMuscleGroups==null?new HashSet<>():secondaryMuscleGroups; this.videoUrl=videoUrl;
        this.imageUrl=imageUrl; this.instructions=instructions; this.active=active; this.workoutLogs=workoutLogs==null?new HashSet<>():workoutLogs;
        this.personalRecords=personalRecords==null?new HashSet<>():personalRecords;
    }
    public String getName(){return name;} public void setName(String v){name=v;}
    public String getOriginalName(){return originalName;} public void setOriginalName(String v){originalName=v;}
    public String getDescription(){return description;} public void setDescription(String v){description=v;}
    public ExerciseCategory getCategory(){return category;} public void setCategory(ExerciseCategory v){category=v;}
    public MuscleGroup getPrimaryMuscleGroup(){return primaryMuscleGroup;} public void setPrimaryMuscleGroup(MuscleGroup v){primaryMuscleGroup=v;}
    public Set<MuscleGroup> getSecondaryMuscleGroups(){return secondaryMuscleGroups;} public void setSecondaryMuscleGroups(Set<MuscleGroup> v){secondaryMuscleGroups=v;}
    public String getVideoUrl(){return videoUrl;} public void setVideoUrl(String v){videoUrl=v;}
    public String getImageUrl(){return imageUrl;} public void setImageUrl(String v){imageUrl=v;}
    public String getInstructions(){return instructions;} public void setInstructions(String v){instructions=v;}
    public String getExternalSource(){return externalSource;} public void setExternalSource(String v){externalSource=v;}
    public String getExternalId(){return externalId;} public void setExternalId(String v){externalId=v;}
    public String getSourceLicense(){return sourceLicense;} public void setSourceLicense(String v){sourceLicense=v;}
    public String getMediaType(){return mediaType;} public void setMediaType(String v){mediaType=v;}
    public String getMediaAttribution(){return mediaAttribution;} public void setMediaAttribution(String v){mediaAttribution=v;}
    public String getEquipment(){return equipment;} public void setEquipment(String v){equipment=v;}
    public String getDifficulty(){return difficulty;} public void setDifficulty(String v){difficulty=v;}
    public String getMovementPattern(){return movementPattern;} public void setMovementPattern(String v){movementPattern=v;}
    public String getExerciseType(){return exerciseType;} public void setExerciseType(String v){exerciseType=v;}
    public boolean isUnilateral(){return unilateral;} public void setUnilateral(boolean v){unilateral=v;}
    public String getContraindications(){return contraindications;} public void setContraindications(String v){contraindications=v;}
    public String getCoachingCues(){return coachingCues;} public void setCoachingCues(String v){coachingCues=v;}
    public String getAiMetadata(){return aiMetadata;} public void setAiMetadata(String v){aiMetadata=v;}
    public boolean isActive(){return active;} public void setActive(boolean v){active=v;}
    public Set<WorkoutLog> getWorkoutLogs(){return workoutLogs;} public void setWorkoutLogs(Set<WorkoutLog> v){workoutLogs=v;}
    public Set<PersonalRecord> getPersonalRecords(){return personalRecords;} public void setPersonalRecords(Set<PersonalRecord> v){personalRecords=v;}

    public static Builder builder(){return new Builder();}
    public static class Builder {
        private String id, createdBy, lastModifiedBy; private LocalDateTime createdDate, lastModifiedDate;
        private String name,description,videoUrl,imageUrl,instructions,movementPattern,exerciseType,contraindications,coachingCues,aiMetadata; private boolean unilateral; private ExerciseCategory category; private MuscleGroup primaryMuscleGroup;
        private Set<MuscleGroup> secondaryMuscleGroups=new HashSet<>(); private boolean active; private Set<WorkoutLog> workoutLogs=new HashSet<>(); private Set<PersonalRecord> personalRecords=new HashSet<>();
        public Builder id(String v){id=v;return this;} public Builder createdDate(LocalDateTime v){createdDate=v;return this;} public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}
        public Builder createdBy(String v){createdBy=v;return this;} public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public Builder name(String v){name=v;return this;} public Builder description(String v){description=v;return this;} public Builder movementPattern(String v){movementPattern=v;return this;} public Builder exerciseType(String v){exerciseType=v;return this;} public Builder unilateral(boolean v){unilateral=v;return this;} public Builder contraindications(String v){contraindications=v;return this;} public Builder coachingCues(String v){coachingCues=v;return this;} public Builder aiMetadata(String v){aiMetadata=v;return this;} public Builder category(ExerciseCategory v){category=v;return this;}
        public Builder primaryMuscleGroup(MuscleGroup v){primaryMuscleGroup=v;return this;} public Builder secondaryMuscleGroups(Set<MuscleGroup> v){secondaryMuscleGroups=v;return this;}
        public Builder videoUrl(String v){videoUrl=v;return this;} public Builder imageUrl(String v){imageUrl=v;return this;} public Builder instructions(String v){instructions=v;return this;}
        public Builder active(boolean v){active=v;return this;} public Builder workoutLogs(Set<WorkoutLog> v){workoutLogs=v;return this;} public Builder personalRecords(Set<PersonalRecord> v){personalRecords=v;return this;}
        public Exercise build(){Exercise result=new Exercise(name,description,category,primaryMuscleGroup,secondaryMuscleGroups,videoUrl,imageUrl,instructions,active,workoutLogs,personalRecords); result.setId(id); result.setCreatedDate(createdDate); result.setLastModifiedDate(lastModifiedDate); result.setCreatedBy(createdBy); result.setLastModifiedBy(lastModifiedBy); result.setMovementPattern(movementPattern); result.setExerciseType(exerciseType); result.setUnilateral(unilateral); result.setContraindications(contraindications); result.setCoachingCues(coachingCues); result.setAiMetadata(aiMetadata); return result;}
    }
}
