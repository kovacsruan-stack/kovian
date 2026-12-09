package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.workout.enums.WorkoutExecutionStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "workout_execution_sessions", indexes = {
        @Index(name = "idx_wes_client_status", columnList = "client_workout_plan_id,status"),
        @Index(name = "idx_wes_client_week_session", columnList = "client_workout_plan_id,week_number,session_number"),
        @Index(name = "idx_wes_started_at", columnList = "started_at")
})
public class WorkoutExecutionSession extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_workout_plan_id", nullable = false)
    private ClientWorkoutPlan clientWorkoutPlan;

    @Column(name = "week_number", nullable = false)
    private Integer weekNumber;

    @Column(name = "session_number", nullable = false)
    private Integer sessionNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private WorkoutExecutionStatus status;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "paused_at")
    private LocalDateTime pausedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "elapsed_seconds", nullable = false)
    private Integer elapsedSeconds = 0;

    @Column(name = "last_heartbeat_at")
    private LocalDateTime lastHeartbeatAt;

    @Column(name = "feedback_rating")
    private Integer feedbackRating;

    @Column(name = "feedback_note", columnDefinition = "TEXT")
    private String feedbackNote;

    public ClientWorkoutPlan getClientWorkoutPlan() { return clientWorkoutPlan; }
    public void setClientWorkoutPlan(ClientWorkoutPlan v) { clientWorkoutPlan = v; }
    public Integer getWeekNumber() { return weekNumber; }
    public void setWeekNumber(Integer v) { weekNumber = v; }
    public Integer getSessionNumber() { return sessionNumber; }
    public void setSessionNumber(Integer v) { sessionNumber = v; }
    public WorkoutExecutionStatus getStatus() { return status; }
    public void setStatus(WorkoutExecutionStatus v) { status = v; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime v) { startedAt = v; }
    public LocalDateTime getPausedAt() { return pausedAt; }
    public void setPausedAt(LocalDateTime v) { pausedAt = v; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime v) { completedAt = v; }
    public Integer getElapsedSeconds() { return elapsedSeconds; }
    public void setElapsedSeconds(Integer v) { elapsedSeconds = v; }
    public LocalDateTime getLastHeartbeatAt() { return lastHeartbeatAt; }
    public void setLastHeartbeatAt(LocalDateTime v) { lastHeartbeatAt = v; }
    public Integer getFeedbackRating() { return feedbackRating; }
    public void setFeedbackRating(Integer v) { feedbackRating = v; }
    public String getFeedbackNote() { return feedbackNote; }
    public void setFeedbackNote(String v) { feedbackNote = v; }
}
