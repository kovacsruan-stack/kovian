package com.dev.quikkkk.modules.progress.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.modules.progress.enums.GoalStatus;
import com.dev.quikkkk.modules.progress.enums.GoalType;
import com.dev.quikkkk.modules.progress.enums.MeasurementUnit;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

@Entity
@Table(name = "goals", indexes = {
        @Index(name = "idx_goal_client", columnList = "client_id"),
        @Index(name = "idx_goal_status", columnList = "status")
})
public class Goal extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "client_id", nullable = false) private ClientProfile client;
    @Column(name = "title", nullable = false, length = 200) private String title;
    @Column(name = "description", columnDefinition = "TEXT") private String description;
    @Enumerated(EnumType.STRING) @Column(name = "goal_type", nullable = false) private GoalType goalType;
    @Column(name = "start_value") private Double startValue;
    @Column(name = "target_value") private Double targetValue;
    @Column(name = "current_value") private Double currentValue;
    @Enumerated(EnumType.STRING) @Column(name = "unit") private MeasurementUnit unit;
    @Column(name = "start_date", nullable = false) private LocalDateTime startDate;
    @Column(name = "target_date") private LocalDateTime targetDate;
    @Column(name = "completion_date") private LocalDateTime completionDate;
    @Enumerated(EnumType.STRING) @Column(name = "status", nullable = false) private GoalStatus status;
    @Column(name = "progress_percentage") private Double progressPercentage;
    @Column(name = "notes", columnDefinition = "TEXT") private String notes;
    @Version private Long version;

    public Goal(){super();}
    public Goal(ClientProfile client,String title,String description,GoalType goalType,Double startValue,Double targetValue,Double currentValue,MeasurementUnit unit,LocalDateTime startDate,LocalDateTime targetDate,LocalDateTime completionDate,GoalStatus status,Double progressPercentage,String notes,Long version){super();this.client=client;this.title=title;this.description=description;this.goalType=goalType;this.startValue=startValue;this.targetValue=targetValue;this.currentValue=currentValue;this.unit=unit;this.startDate=startDate;this.targetDate=targetDate;this.completionDate=completionDate;this.status=status;this.progressPercentage=progressPercentage;this.notes=notes;this.version=version;}
    public ClientProfile getClient(){return client;} public void setClient(ClientProfile v){client=v;} public String getTitle(){return title;} public void setTitle(String v){title=v;} public String getDescription(){return description;} public void setDescription(String v){description=v;}
    public GoalType getGoalType(){return goalType;} public void setGoalType(GoalType v){goalType=v;} public Double getStartValue(){return startValue;} public void setStartValue(Double v){startValue=v;} public Double getTargetValue(){return targetValue;} public void setTargetValue(Double v){targetValue=v;} public Double getCurrentValue(){return currentValue;} public void setCurrentValue(Double v){currentValue=v;} public MeasurementUnit getUnit(){return unit;} public void setUnit(MeasurementUnit v){unit=v;}
    public LocalDateTime getStartDate(){return startDate;} public void setStartDate(LocalDateTime v){startDate=v;} public LocalDateTime getTargetDate(){return targetDate;} public void setTargetDate(LocalDateTime v){targetDate=v;} public LocalDateTime getCompletionDate(){return completionDate;} public void setCompletionDate(LocalDateTime v){completionDate=v;} public GoalStatus getStatus(){return status;} public void setStatus(GoalStatus v){status=v;} public Double getProgressPercentage(){return progressPercentage;} public void setProgressPercentage(Double v){progressPercentage=v;} public String getNotes(){return notes;} public void setNotes(String v){notes=v;} public Long getVersion(){return version;} public void setVersion(Long v){version=v;}
    public void trackProgress(Double newValue,String newNotes){if(!status.equals(GoalStatus.ACTIVE))throw new BusinessException(ErrorCode.GOAL_NOT_ACTIVE);currentValue=newValue;if(newNotes!=null&&!newNotes.isBlank())notes=newNotes;recalculateProgressPercentage();}
    public void complete(){if(status==GoalStatus.COMPLETED)throw new BusinessException(ErrorCode.GOAL_ALREADY_COMPLETED);status=GoalStatus.COMPLETED;completionDate=LocalDateTime.now();progressPercentage=100.0;}
    private void recalculateProgressPercentage(){if(startValue==null||targetValue==null||currentValue==null){progressPercentage=0.0;return;}if(startValue.equals(targetValue)){progressPercentage=100.0;return;}double totalDiff=targetValue-startValue;double currentDiff=currentValue-startValue;progressPercentage=Math.min(100.0,Math.max(0.0,(currentDiff/totalDiff)*100));}
    public static Builder builder(){return new Builder();}
    public static class Builder{
        private ClientProfile client;private String title,description;private GoalType goalType;private Double startValue,targetValue,currentValue,progressPercentage;private MeasurementUnit unit;private LocalDateTime startDate,targetDate,completionDate;private GoalStatus status;private String notes;private Long version;private String id;private LocalDateTime createdDate,lastModifiedDate;private String createdBy,lastModifiedBy;
        public Builder client(ClientProfile v){client=v;return this;}public Builder title(String v){title=v;return this;}public Builder description(String v){description=v;return this;}public Builder goalType(GoalType v){goalType=v;return this;}public Builder startValue(Double v){startValue=v;return this;}public Builder targetValue(Double v){targetValue=v;return this;}public Builder currentValue(Double v){currentValue=v;return this;}public Builder unit(MeasurementUnit v){unit=v;return this;}public Builder startDate(LocalDateTime v){startDate=v;return this;}public Builder targetDate(LocalDateTime v){targetDate=v;return this;}public Builder completionDate(LocalDateTime v){completionDate=v;return this;}public Builder status(GoalStatus v){status=v;return this;}public Builder progressPercentage(Double v){progressPercentage=v;return this;}public Builder notes(String v){notes=v;return this;}public Builder version(Long v){version=v;return this;}public Builder id(String v){id=v;return this;}public Builder createdDate(LocalDateTime v){createdDate=v;return this;}public Builder lastModifiedDate(LocalDateTime v){lastModifiedDate=v;return this;}public Builder createdBy(String v){createdBy=v;return this;}public Builder lastModifiedBy(String v){lastModifiedBy=v;return this;}
        public Goal build(){Goal r=new Goal(client,title,description,goalType,startValue,targetValue,currentValue,unit,startDate,targetDate,completionDate,status,progressPercentage,notes,version);r.setId(id);r.setCreatedDate(createdDate);r.setLastModifiedDate(lastModifiedDate);r.setCreatedBy(createdBy);r.setLastModifiedBy(lastModifiedBy);return r;}
    }
}
