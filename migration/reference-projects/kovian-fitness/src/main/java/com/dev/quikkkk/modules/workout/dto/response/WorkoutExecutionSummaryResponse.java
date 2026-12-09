package com.dev.quikkkk.modules.workout.dto.response;

import com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class WorkoutExecutionSummaryResponse {
    private String executionId;
    private String assignmentId;
    private String planName;
    private Integer weekNumber;
    private Integer sessionNumber;
    private WorkoutExecutionStatus status;
    private Integer prescribedExercises;
    private Integer completedExercises;
    private Integer completedSets;
    private Integer totalReps;
    private BigDecimal totalVolumeKg;
    private BigDecimal previousTotalVolumeKg;
    private BigDecimal volumeChangePercent;
    private BigDecimal averageRpe;
    private BigDecimal sessionAdherencePercent;
    private Integer feedbackRating;
    private String feedbackNote;
    private LocalDateTime completedAt;
}
