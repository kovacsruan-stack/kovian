package com.dev.quikkkk.modules.progress.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.progress.enums.PersonalRecordUnit;
import com.dev.quikkkk.modules.progress.enums.RecordType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

@Entity
@Table(name = "personal_records", indexes = {
        @Index(name = "idx_pr_client_exercise", columnList = "client_id, exercise_id"),
        @Index(name = "idx_pr_date", columnList = "record_date DESC")
}, uniqueConstraints = @UniqueConstraint(name = "uk_active_personal_record", columnNames = {"client_id", "exercise_id", "record_type", "is_current_best"}))
public class PersonalRecord extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "client_id", nullable = false) private ClientProfile client;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "exercise_id", nullable = false) private Exercise exercise;
    @Enumerated(EnumType.STRING) @Column(name = "record_type", nullable = false) private RecordType recordType;
    @Column(name = "value", nullable = false) private Double value;
    @Enumerated(EnumType.STRING) @Column(name = "unit") private PersonalRecordUnit unit;
    @Column(name = "record_date", nullable = false) private LocalDateTime recordDate;
    @Column(name = "previous_record") private Double previousRecord;
    @Column(name = "notes", columnDefinition = "TEXT") private String notes;
    @Column(name = "video_url") private String videoUrl;
    @Column(name = "is_current_best") private Boolean isCurrentBest;

    public PersonalRecord(){super();}
    public PersonalRecord(ClientProfile client, Exercise exercise, RecordType recordType, Double value, PersonalRecordUnit unit, LocalDateTime recordDate, Double previousRecord, String notes, String videoUrl, Boolean isCurrentBest){super();this.client=client;this.exercise=exercise;this.recordType=recordType;this.value=value;this.unit=unit;this.recordDate=recordDate;this.previousRecord=previousRecord;this.notes=notes;this.videoUrl=videoUrl;this.isCurrentBest=isCurrentBest;}
    public ClientProfile getClient(){return client;} public void setClient(ClientProfile v){client=v;}
    public Exercise getExercise(){return exercise;} public void setExercise(Exercise v){exercise=v;}
    public RecordType getRecordType(){return recordType;} public void setRecordType(RecordType v){recordType=v;}
    public Double getValue(){return value;} public void setValue(Double v){value=v;}
    public PersonalRecordUnit getUnit(){return unit;} public void setUnit(PersonalRecordUnit v){unit=v;}
    public LocalDateTime getRecordDate(){return recordDate;} public void setRecordDate(LocalDateTime v){recordDate=v;}
    public Double getPreviousRecord(){return previousRecord;} public void setPreviousRecord(Double v){previousRecord=v;}
    public String getNotes(){return notes;} public void setNotes(String v){notes=v;}
    public String getVideoUrl(){return videoUrl;} public void setVideoUrl(String v){videoUrl=v;}
    public Boolean getIsCurrentBest(){return isCurrentBest;} public void setIsCurrentBest(Boolean v){isCurrentBest=v;}
    public static Builder builder(){return new Builder();}
    public static class Builder{
        private ClientProfile client;private Exercise exercise;private RecordType recordType;private Double value;private PersonalRecordUnit unit;private LocalDateTime recordDate;private Double previousRecord;private String notes;private String videoUrl;private Boolean isCurrentBest;private String id;private LocalDateTime createdDate,lastModifiedDate;private String createdBy,lastModifiedBy;
        public Builder client(ClientProfile v){client=v;return this;}public Builder exercise(Exercise v){exercise=v;return this;}public Builder recordType(RecordType v){recordType=v;return this;}public Builder value(Double v){value=v;return this;}public Builder unit(PersonalRecordUnit v){unit=v;return this;}public Builder recordDate(LocalDateTime v){recordDate=v;return this;}public Builder previousRecord(Double v){previousRecord=v;return this;}public Builder notes(String v){notes=v;return this;}public Builder videoUrl(String v){videoUrl=v;return this;}public Builder isCurrentBest(Boolean v){isCurrentBest=v;return this;}public Builder id(String v){id=v;return this;}public Builder createdDate(LocalDateTime v){createdDate=v;return this;}public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}public Builder createdBy(String v){createdBy=v;return this;}public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public PersonalRecord build(){PersonalRecord r=new PersonalRecord(client,exercise,recordType,value,unit,recordDate,previousRecord,notes,videoUrl,isCurrentBest);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}
    }
}
