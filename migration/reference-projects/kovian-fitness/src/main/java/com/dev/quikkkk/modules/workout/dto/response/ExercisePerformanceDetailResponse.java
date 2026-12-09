package com.dev.quikkkk.modules.workout.dto.response;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
public record ExercisePerformanceDetailResponse(
 String assignmentId, String exerciseId, String exerciseName,
 int sessionsAnalyzed, int setsAnalyzed, int repsAnalyzed,
 BigDecimal totalVolumeKg, BigDecimal bestLoadKg, Integer bestReps,
 BigDecimal bestVolumeKg, BigDecimal bestEstimatedOneRepMaxKg,
 BigDecimal latestVolumeKg, BigDecimal previousVolumeKg,
 BigDecimal volumeChangePercent, BigDecimal loadChangePercent,
 String trend, List<ExercisePerformanceSetResponse> sets
) {}