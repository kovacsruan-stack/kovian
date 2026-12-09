package com.dev.quikkkk.modules.workout.dto.response;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record ExercisePerformanceSetResponse(
 String logId, LocalDateTime workoutDate, Integer setNumber, Integer repsCompleted,
 BigDecimal weightUsed, BigDecimal rpe, Integer rir, BigDecimal volumeKg,
 BigDecimal estimatedOneRepMaxKg, String notes
) {}