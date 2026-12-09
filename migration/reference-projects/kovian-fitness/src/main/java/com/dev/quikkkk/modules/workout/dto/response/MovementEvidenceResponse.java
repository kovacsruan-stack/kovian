package com.dev.quikkkk.modules.workout.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class MovementEvidenceResponse {
    private String id;
    private String workoutLogId;
    private String exerciseId;
    private Integer schemaVersion;
    private LocalDateTime capturedAt;
    private Integer repetitions;
    private Double romDegrees;
    private Double averageRepDurationMs;
    private Double tempoConcentricMs;
    private Double tempoEccentricMs;
    private Double asymmetryPercent;
    private Double confidence;
    private Integer sampleCount;
    private Double validSampleRatio;
    private String quality;
    private String source;
    private boolean rawVideoPersisted;
    private boolean rawFramesPersisted;
    private Integer weekNumber;
    private Integer sessionNumber;
}
