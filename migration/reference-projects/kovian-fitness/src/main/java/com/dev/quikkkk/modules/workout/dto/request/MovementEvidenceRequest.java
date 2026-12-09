package com.dev.quikkkk.modules.workout.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MovementEvidenceRequest {
    @NotBlank
    private String exerciseId;

    @NotNull
    @Min(1)
    private Integer schemaVersion;

    @NotBlank
    private String capturedAt;

    @NotNull
    @Min(0)
    private Integer repetitions;

    @DecimalMin("0.0")
    private Double romDegrees;

    @DecimalMin("0.0")
    private Double averageRepDurationMs;

    @DecimalMin("0.0")
    private Double tempoConcentricMs;

    @DecimalMin("0.0")
    private Double tempoEccentricMs;

    @DecimalMin("0.0")
    private Double asymmetryPercent;

    @NotNull
    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private Double confidence;

    @NotNull
    @Min(0)
    private Integer sampleCount;

    @NotNull
    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private Double validSampleRatio;

    @NotBlank
    private String quality;

    @NotBlank
    private String source;

    private Boolean rawVideoPersisted;
    private Boolean rawFramesPersisted;
    private Integer weekNumber;
    private Integer sessionNumber;
}
