package com.dev.quikkkk.modules.workout.dto.response;

import com.dev.quikkkk.modules.workout.enums.ProgressionStrategy;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class ProgressionAnalysisResponse {
    private String workoutPlanExerciseId;
    private String assignmentId;
    private ProgressionStrategy strategy;
    private boolean eligible;
    private int sessionsAnalyzed;
    private int setsAnalyzed;
    private BigDecimal targetLoadKg;
    private Integer targetMinReps;
    private Integer targetMaxReps;
    private BigDecimal latestAverageLoadKg;
    private BigDecimal latestAverageReps;
    private BigDecimal latestAverageRpe;
    private BigDecimal latestAverageRir;
    private BigDecimal oldestAverageLoadKg;
    private BigDecimal oldestAverageReps;
    private BigDecimal latestVolumeKg;
    private BigDecimal oldestVolumeKg;
    private BigDecimal loadChangePercent;
    private BigDecimal volumeChangePercent;
    private String performanceTrend;
    private BigDecimal suggestedLoadKg;
    private Integer suggestedReps;
    private String action;
    private String reason;
}
