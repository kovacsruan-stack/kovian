ALTER TABLE commercial_plans
    ADD COLUMN IF NOT EXISTS trainer_id VARCHAR(36);

UPDATE commercial_plans cp
SET trainer_id = tp.id
FROM trainer_profiles tp
WHERE cp.trainer_id IS NULL
  AND cp.created_by = tp.user_id;

ALTER TABLE commercial_plans
    DROP CONSTRAINT IF EXISTS fk_commercial_plan_trainer;

ALTER TABLE commercial_plans
    ADD CONSTRAINT fk_commercial_plan_trainer
    FOREIGN KEY (trainer_id) REFERENCES trainer_profiles(id);

CREATE INDEX IF NOT EXISTS idx_commercial_plan_trainer
    ON commercial_plans(trainer_id);
