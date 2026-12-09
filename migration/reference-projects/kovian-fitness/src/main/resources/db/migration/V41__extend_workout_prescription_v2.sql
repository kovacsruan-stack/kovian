ALTER TABLE workout_plan_exercises
    ADD COLUMN IF NOT EXISTS target_load_kg NUMERIC(8,2),
    ADD COLUMN IF NOT EXISTS target_rpe NUMERIC(3,1),
    ADD COLUMN IF NOT EXISTS target_rir INTEGER,
    ADD COLUMN IF NOT EXISTS tempo VARCHAR(20),
    ADD COLUMN IF NOT EXISTS technique VARCHAR(40) NOT NULL DEFAULT 'NONE';

ALTER TABLE workout_plan_exercises
    ADD CONSTRAINT ck_wpe_target_load_non_negative CHECK (target_load_kg IS NULL OR target_load_kg >= 0),
    ADD CONSTRAINT ck_wpe_target_rpe_range CHECK (target_rpe IS NULL OR (target_rpe >= 0 AND target_rpe <= 10)),
    ADD CONSTRAINT ck_wpe_target_rir_non_negative CHECK (target_rir IS NULL OR target_rir >= 0),
    ADD CONSTRAINT ck_wpe_technique_valid CHECK (technique IN ('NONE','DROP_SET','REST_PAUSE','CLUSTER','SUPERSET','TRI_SET','GIANT_SET','MYO_REPS','AMRAP','EMOM','CIRCUIT','TEMPO','ISOMETRIC'));

CREATE INDEX IF NOT EXISTS idx_wpe_plan_day_order
    ON workout_plan_exercises(workout_plan_id, day_number, order_index);
