CREATE TABLE movement_evidence (
    id VARCHAR(36) PRIMARY KEY,
    workout_log_id VARCHAR(36) NOT NULL,
    exercise_id VARCHAR(36) NOT NULL,
    execution_session_id VARCHAR(36),
    schema_version INTEGER NOT NULL,
    captured_at TIMESTAMP NOT NULL,
    repetitions INTEGER NOT NULL,
    rom_degrees DOUBLE PRECISION,
    average_rep_duration_ms DOUBLE PRECISION,
    tempo_concentric_ms DOUBLE PRECISION,
    tempo_eccentric_ms DOUBLE PRECISION,
    asymmetry_percent DOUBLE PRECISION,
    confidence DOUBLE PRECISION NOT NULL,
    sample_count INTEGER NOT NULL,
    valid_sample_ratio DOUBLE PRECISION NOT NULL,
    quality VARCHAR(12) NOT NULL,
    source VARCHAR(40) NOT NULL,
    raw_video_persisted BOOLEAN NOT NULL DEFAULT FALSE,
    raw_frames_persisted BOOLEAN NOT NULL DEFAULT FALSE,
    week_number INTEGER,
    session_number INTEGER,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(36) NOT NULL,
    last_modified_by VARCHAR(36),
    CONSTRAINT uk_movement_evidence_log UNIQUE (workout_log_id),
    CONSTRAINT fk_movement_evidence_log FOREIGN KEY (workout_log_id) REFERENCES workout_logs(id),
    CONSTRAINT fk_movement_evidence_exercise FOREIGN KEY (exercise_id) REFERENCES exercises(id),
    CONSTRAINT fk_movement_evidence_session FOREIGN KEY (execution_session_id) REFERENCES workout_execution_sessions(id),
    CONSTRAINT ck_movement_evidence_version_v100 CHECK (schema_version >= 1),
    CONSTRAINT ck_movement_evidence_reps_v100 CHECK (repetitions >= 0),
    CONSTRAINT ck_movement_evidence_confidence_v100 CHECK (confidence BETWEEN 0 AND 1),
    CONSTRAINT ck_movement_evidence_ratio_v100 CHECK (valid_sample_ratio BETWEEN 0 AND 1),
    CONSTRAINT ck_movement_evidence_samples_v100 CHECK (sample_count >= 0),
    CONSTRAINT ck_movement_evidence_metrics_v100 CHECK (
        (rom_degrees IS NULL OR rom_degrees >= 0) AND
        (average_rep_duration_ms IS NULL OR average_rep_duration_ms >= 0) AND
        (tempo_concentric_ms IS NULL OR tempo_concentric_ms >= 0) AND
        (tempo_eccentric_ms IS NULL OR tempo_eccentric_ms >= 0) AND
        (asymmetry_percent IS NULL OR asymmetry_percent >= 0)
    ),
    CONSTRAINT ck_movement_evidence_quality_v100 CHECK (quality IN ('LOW','FAIR','GOOD','EXCELLENT')),
    CONSTRAINT ck_movement_evidence_source_v100 CHECK (source = 'browser-pose'),
    CONSTRAINT ck_movement_evidence_privacy_v100 CHECK (raw_video_persisted = FALSE AND raw_frames_persisted = FALSE)
);

CREATE INDEX idx_movement_evidence_exercise_captured
    ON movement_evidence(exercise_id, captured_at DESC);
CREATE INDEX idx_movement_evidence_session
    ON movement_evidence(execution_session_id, captured_at DESC);
