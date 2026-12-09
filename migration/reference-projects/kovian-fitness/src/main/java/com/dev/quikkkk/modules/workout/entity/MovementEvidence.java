package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "movement_evidence", indexes = {
        @Index(name = "idx_movement_evidence_log", columnList = "workout_log_id"),
        @Index(name = "idx_movement_evidence_exercise_captured", columnList = "exercise_id,captured_at DESC"),
        @Index(name = "idx_movement_evidence_session", columnList = "execution_session_id,captured_at DESC")
}, uniqueConstraints = {
        @UniqueConstraint(name = "uk_movement_evidence_log", columnNames = "workout_log_id")
})
public class MovementEvidence extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workout_log_id", nullable = false)
    private WorkoutLog workoutLog;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exercise_id", nullable = false)
    private Exercise exercise;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "execution_session_id")
    private WorkoutExecutionSession executionSession;

    @Column(name = "schema_version", nullable = false)
    private Integer schemaVersion;

    @Column(name = "captured_at", nullable = false)
    private LocalDateTime capturedAt;

    @Column(name = "repetitions", nullable = false)
    private Integer repetitions;

    @Column(name = "rom_degrees")
    private Double romDegrees;

    @Column(name = "average_rep_duration_ms")
    private Double averageRepDurationMs;

    @Column(name = "tempo_concentric_ms")
    private Double tempoConcentricMs;

    @Column(name = "tempo_eccentric_ms")
    private Double tempoEccentricMs;

    @Column(name = "asymmetry_percent")
    private Double asymmetryPercent;

    @Column(name = "confidence", nullable = false)
    private Double confidence;

    @Column(name = "sample_count", nullable = false)
    private Integer sampleCount;

    @Column(name = "valid_sample_ratio", nullable = false)
    private Double validSampleRatio;

    @Column(name = "quality", nullable = false, length = 12)
    private String quality;

    @Column(name = "source", nullable = false, length = 40)
    private String source;

    @Column(name = "raw_video_persisted", nullable = false)
    private boolean rawVideoPersisted;

    @Column(name = "raw_frames_persisted", nullable = false)
    private boolean rawFramesPersisted;

    @Column(name = "week_number")
    private Integer weekNumber;

    @Column(name = "session_number")
    private Integer sessionNumber;

    public WorkoutLog getWorkoutLog() { return workoutLog; }
    public void setWorkoutLog(WorkoutLog value) { workoutLog = value; }
    public Exercise getExercise() { return exercise; }
    public void setExercise(Exercise value) { exercise = value; }
    public WorkoutExecutionSession getExecutionSession() { return executionSession; }
    public void setExecutionSession(WorkoutExecutionSession value) { executionSession = value; }
    public Integer getSchemaVersion() { return schemaVersion; }
    public void setSchemaVersion(Integer value) { schemaVersion = value; }
    public LocalDateTime getCapturedAt() { return capturedAt; }
    public void setCapturedAt(LocalDateTime value) { capturedAt = value; }
    public Integer getRepetitions() { return repetitions; }
    public void setRepetitions(Integer value) { repetitions = value; }
    public Double getRomDegrees() { return romDegrees; }
    public void setRomDegrees(Double value) { romDegrees = value; }
    public Double getAverageRepDurationMs() { return averageRepDurationMs; }
    public void setAverageRepDurationMs(Double value) { averageRepDurationMs = value; }
    public Double getTempoConcentricMs() { return tempoConcentricMs; }
    public void setTempoConcentricMs(Double value) { tempoConcentricMs = value; }
    public Double getTempoEccentricMs() { return tempoEccentricMs; }
    public void setTempoEccentricMs(Double value) { tempoEccentricMs = value; }
    public Double getAsymmetryPercent() { return asymmetryPercent; }
    public void setAsymmetryPercent(Double value) { asymmetryPercent = value; }
    public Double getConfidence() { return confidence; }
    public void setConfidence(Double value) { confidence = value; }
    public Integer getSampleCount() { return sampleCount; }
    public void setSampleCount(Integer value) { sampleCount = value; }
    public Double getValidSampleRatio() { return validSampleRatio; }
    public void setValidSampleRatio(Double value) { validSampleRatio = value; }
    public String getQuality() { return quality; }
    public void setQuality(String value) { quality = value; }
    public String getSource() { return source; }
    public void setSource(String value) { source = value; }
    public boolean isRawVideoPersisted() { return rawVideoPersisted; }
    public void setRawVideoPersisted(boolean value) { rawVideoPersisted = value; }
    public boolean isRawFramesPersisted() { return rawFramesPersisted; }
    public void setRawFramesPersisted(boolean value) { rawFramesPersisted = value; }
    public Integer getWeekNumber() { return weekNumber; }
    public void setWeekNumber(Integer value) { weekNumber = value; }
    public Integer getSessionNumber() { return sessionNumber; }
    public void setSessionNumber(Integer value) { sessionNumber = value; }
}
