ALTER TABLE workout_logs
    ADD COLUMN IF NOT EXISTS workout_plan_exercise_id VARCHAR(36);

ALTER TABLE workout_logs
    DROP CONSTRAINT IF EXISTS fk_workout_logs_plan_exercise;

ALTER TABLE workout_logs
    ADD CONSTRAINT fk_workout_logs_plan_exercise
    FOREIGN KEY (workout_plan_exercise_id)
    REFERENCES workout_plan_exercises(id);

CREATE INDEX IF NOT EXISTS idx_wlog_plan_exercise
    ON workout_logs(workout_plan_exercise_id);
