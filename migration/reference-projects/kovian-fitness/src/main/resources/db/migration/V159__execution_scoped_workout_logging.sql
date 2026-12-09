-- Block 62: execution-scoped workout logging and duplicate protection.
-- Workout log set-number uniqueness already exists in V44 and is intentionally reused.

ALTER TABLE workout_logs
    ADD COLUMN IF NOT EXISTS execution_session_id VARCHAR(36);

ALTER TABLE workout_logs
    DROP CONSTRAINT IF EXISTS fk_workout_logs_execution_session;

ALTER TABLE workout_logs
    ADD CONSTRAINT fk_workout_logs_execution_session
    FOREIGN KEY (execution_session_id)
    REFERENCES workout_execution_sessions(id);

CREATE INDEX IF NOT EXISTS idx_wlog_execution_session
    ON workout_logs(execution_session_id);

CREATE UNIQUE INDEX IF NOT EXISTS uq_wlog_execution_prescription
    ON workout_logs(execution_session_id, workout_plan_exercise_id)
    WHERE execution_session_id IS NOT NULL
      AND workout_plan_exercise_id IS NOT NULL;
