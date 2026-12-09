package com.dev.quikkkk.modules.workout.dto.response;

import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class PerformanceSessionPointResponse {
    private LocalDateTime date;
    private int sets;
    private int reps;
    private BigDecimal volumeKg;
    private BigDecimal averageLoadKg;
    private BigDecimal averageRpe;
    private BigDecimal averageRir;
    private BigDecimal estimatedOneRepMaxKg;
}