-- Macroblock 7: make open workout execution slots concurrency-safe.
-- A client can have at most one ACTIVE/PAUSED execution for the same assignment/week/session.

CREATE UNIQUE INDEX IF NOT EXISTS uq_wes_open_assignment_week_session
    ON workout_execution_sessions(client_workout_plan_id, week_number, session_number)
    WHERE status IN ('ACTIVE', 'PAUSED');
