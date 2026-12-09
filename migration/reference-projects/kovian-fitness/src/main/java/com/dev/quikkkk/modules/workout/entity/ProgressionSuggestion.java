package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.workout.enums.ProgressionStrategy;
import com.dev.quikkkk.modules.workout.enums.ProgressionSuggestionStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "progression_suggestions", indexes = {
        @Index(name = "idx_prog_suggestion_assignment", columnList = "assignment_id"),
        @Index(name = "idx_prog_suggestion_plan_exercise", columnList = "workout_plan_exercise_id"),
        @Index(name = "idx_prog_suggestion_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
public class ProgressionSuggestion extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workout_plan_exercise_id", nullable = false)
    private WorkoutPlanExercise workoutPlanExercise;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assignment_id", nullable = false)
    private ClientWorkoutPlan assignment;

    @Enumerated(EnumType.STRING)
    @Column(name = "strategy", nullable = false, length = 30)
    private ProgressionStrategy strategy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ProgressionSuggestionStatus status = ProgressionSuggestionStatus.PENDING;

    @Column(name = "suggested_load_kg", precision = 8, scale = 2)
    private BigDecimal suggestedLoadKg;

    @Column(name = "suggested_reps")
    private Integer suggestedReps;

    @Column(name = "action", nullable = false, length = 40)
    private String action;

    @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(name = "reviewer_user_id", length = 100)
    private String reviewerUserId;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "applied_at")
    private LocalDateTime appliedAt;

    @Column(name = "review_note", length = 1000)
    private String reviewNote;
}
