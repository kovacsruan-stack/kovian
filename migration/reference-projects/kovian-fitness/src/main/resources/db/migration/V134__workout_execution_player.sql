CREATE TABLE workout_execution_sessions (
    id VARCHAR(36) PRIMARY KEY,
    client_workout_plan_id VARCHAR(36) NOT NULL REFERENCES client_workout_plans(id),
    week_number INTEGER NOT NULL CHECK (week_number >= 1),
    session_number INTEGER NOT NULL CHECK (session_number >= 1),
    status VARCHAR(20) NOT NULL,
    started_at TIMESTAMP NOT NULL,
    paused_at TIMESTAMP NULL,
    completed_at TIMESTAMP NULL,
    elapsed_seconds INTEGER NOT NULL DEFAULT 0 CHECK (elapsed_seconds >= 0),
    last_heartbeat_at TIMESTAMP NULL,
    feedback_rating INTEGER NULL CHECK (feedback_rating BETWEEN 1 AND 5),
    feedback_note TEXT NULL,
    created_date TIMESTAMP NULL,
    last_modified_date TIMESTAMP NULL,
    created_by VARCHAR(255) NULL,
    last_modified_by VARCHAR(255) NULL
);

CREATE INDEX idx_wes_client_status ON workout_execution_sessions(client_workout_plan_id, status);
CREATE INDEX idx_wes_client_week_session ON workout_execution_sessions(client_workout_plan_id, week_number, session_number);
CREATE INDEX idx_wes_started_at ON workout_execution_sessions(started_at);

ALTER TABLE workout_execution_sessions
    ADD CONSTRAINT ck_wes_status
    CHECK (status IN ('ACTIVE','PAUSED','COMPLETED','ABANDONED'));

COMMENT ON TABLE workout_execution_sessions IS 'Stateful student workout player execution sessions. Operational workout truth remains in workout logs.';