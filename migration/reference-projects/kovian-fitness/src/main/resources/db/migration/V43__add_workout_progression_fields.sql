ALTER TABLE workout_plan_exercises
    ADD COLUMN IF NOT EXISTS min_reps INTEGER,
    ADD COLUMN IF NOT EXISTS max_reps INTEGER,
    ADD COLUMN IF NOT EXISTS progression_strategy VARCHAR(30) NOT NULL DEFAULT 'NONE',
    ADD COLUMN IF NOT EXISTS progression_value NUMERIC(8,2);

ALTER TABLE workout_plan_exercises
    ADD CONSTRAINT ck_wpe_min_reps_positive CHECK (min_reps IS NULL OR min_reps > 0),
    ADD CONSTRAINT ck_wpe_max_reps_positive CHECK (max_reps IS NULL OR max_reps > 0),
    ADD CONSTRAINT ck_wpe_rep_range_valid CHECK (min_reps IS NULL OR max_reps IS NULL OR min_reps <= max_reps),
    ADD CONSTRAINT ck_wpe_progression_value_non_negative CHECK (progression_value IS NULL OR progression_value >= 0),
    ADD CONSTRAINT ck_wpe_progression_strategy_valid CHECK (progression_strategy IN ('NONE','ADD_LOAD','ADD_REPS','DOUBLE_PROGRESSION','PERCENT_LOAD','RPE_AUTOREGULATION'));

CREATE INDEX IF NOT EXISTS idx_wpe_progression_strategy ON workout_plan_exercises(progression_strategy);
