package com.dev.quikkkk.modules.workout.dto.response;

import com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class WorkoutExecutionSessionResponse {
    private String id;
    private String assignmentId;
    private String planName;
    private Integer weekNumber;
    private Integer sessionNumber;
    private WorkoutExecutionStatus status;
    private LocalDateTime startedAt;
    private LocalDateTime pausedAt;
    private LocalDateTime completedAt;
    private Integer elapsedSeconds;
    private LocalDateTime lastHeartbeatAt;
    private Integer feedbackRating;
    private String feedbackNote;
}
