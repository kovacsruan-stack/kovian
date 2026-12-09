package com.dev.quikkkk.modules.workout.dto.response;

import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class ExercisePerformanceResponse {
    private String assignmentId;
    private String exerciseId;
    private String exerciseName;
    private int sessionsAnalyzed;
    private int setsAnalyzed;
    private int repsAnalyzed;
    private BigDecimal totalVolumeKg;
    private BigDecimal averageLoadKg;
    private BigDecimal averageRpe;
    private BigDecimal averageRir;
    private BigDecimal bestLoadKg;
    private Integer bestReps;
    private BigDecimal bestVolumeKg;
    private BigDecimal bestEstimatedOneRepMaxKg;
    private BigDecimal latestVolumeKg;
    private BigDecimal previousVolumeKg;
    private BigDecimal loadChangePercent;
    private BigDecimal volumeChangePercent;
    private String performanceTrend;
    private List<PerformanceSessionPointResponse> sessions;
}