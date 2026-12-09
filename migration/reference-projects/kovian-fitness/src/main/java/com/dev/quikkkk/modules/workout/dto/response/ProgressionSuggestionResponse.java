package com.dev.quikkkk.modules.workout.dto.response;

import com.dev.quikkkk.modules.workout.enums.ProgressionStrategy;
import com.dev.quikkkk.modules.workout.enums.ProgressionSuggestionStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class ProgressionSuggestionResponse {
    private String id;
    private String workoutPlanExerciseId;
    private String assignmentId;
    private ProgressionStrategy strategy;
    private ProgressionSuggestionStatus status;
    private BigDecimal suggestedLoadKg;
    private Integer suggestedReps;
    private String action;
    private String reason;
    private String reviewerUserId;
    private LocalDateTime reviewedAt;
    private LocalDateTime appliedAt;
    private String reviewNote;
}
