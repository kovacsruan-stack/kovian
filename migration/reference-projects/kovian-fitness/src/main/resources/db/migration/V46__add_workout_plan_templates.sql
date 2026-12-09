ALTER TABLE workout_plans
    ADD COLUMN IF NOT EXISTS is_template BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX IF NOT EXISTS idx_workout_template_trainer
    ON workout_plans(trainer_id, is_template);

UPDATE workout_plans
SET is_template = FALSE
WHERE is_template IS NULL;
