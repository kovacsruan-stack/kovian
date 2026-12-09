CREATE TABLE workout_log_sets
(
    id                 VARCHAR(36)  NOT NULL,
    workout_log_id     VARCHAR(36)  NOT NULL,
    set_number         INTEGER      NOT NULL,
    reps_completed     INTEGER,
    weight_used        NUMERIC(8,2),
    duration_seconds   INTEGER,
    rpe                NUMERIC(3,1),
    rir                INTEGER,
    notes              TEXT,
    created_date       TIMESTAMP    NOT NULL,
    last_modified_date TIMESTAMP,
    created_by         VARCHAR(255) NOT NULL,
    last_modified_by   VARCHAR(255),
    CONSTRAINT pk_workout_log_sets PRIMARY KEY (id),
    CONSTRAINT uq_workout_log_set_number UNIQUE (workout_log_id, set_number),
    CONSTRAINT fk_workout_log_sets_log FOREIGN KEY (workout_log_id)
        REFERENCES workout_logs (id) ON DELETE CASCADE,
    CONSTRAINT ck_workout_log_set_number_positive CHECK (set_number >= 1),
    CONSTRAINT ck_workout_log_set_reps_positive CHECK (reps_completed IS NULL OR reps_completed >= 1),
    CONSTRAINT ck_workout_log_set_weight_non_negative CHECK (weight_used IS NULL OR weight_used >= 0),
    CONSTRAINT ck_workout_log_set_duration_non_negative CHECK (duration_seconds IS NULL OR duration_seconds >= 0),
    CONSTRAINT ck_workout_log_set_rpe_range CHECK (rpe IS NULL OR (rpe >= 0 AND rpe <= 10)),
    CONSTRAINT ck_workout_log_set_rir_non_negative CHECK (rir IS NULL OR rir >= 0)
);

CREATE INDEX idx_workout_log_sets_log_set ON workout_log_sets (workout_log_id, set_number);
CREATE INDEX idx_workout_log_sets_rpe ON workout_log_sets (rpe);
