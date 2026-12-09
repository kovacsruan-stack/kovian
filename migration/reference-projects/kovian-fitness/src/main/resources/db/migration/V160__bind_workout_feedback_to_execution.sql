-- Block 63: bind rich workout feedback to a concrete workout execution.

ALTER TABLE workout_feedbacks
    ADD COLUMN IF NOT EXISTS execution_session_id VARCHAR(36);

ALTER TABLE workout_feedbacks
    DROP CONSTRAINT IF EXISTS fk_workout_feedback_execution_session;

ALTER TABLE workout_feedbacks
    ADD CONSTRAINT fk_workout_feedback_execution_session
    FOREIGN KEY (execution_session_id)
    REFERENCES workout_execution_sessions(id);

CREATE INDEX IF NOT EXISTS idx_workout_feedback_execution
    ON workout_feedbacks(execution_session_id);

CREATE UNIQUE INDEX IF NOT EXISTS uq_workout_feedback_execution_session
    ON workout_feedbacks(execution_session_id)
    WHERE execution_session_id IS NOT NULL;

ALTER TABLE workout_feedbacks
    DROP CONSTRAINT IF EXISTS ck_workout_feedback_context;

ALTER TABLE workout_feedbacks
    ADD CONSTRAINT ck_workout_feedback_context
    CHECK (
        workout_plan_id IS NOT NULL
        OR training_session_id IS NOT NULL
        OR execution_session_id IS NOT NULL
    );
