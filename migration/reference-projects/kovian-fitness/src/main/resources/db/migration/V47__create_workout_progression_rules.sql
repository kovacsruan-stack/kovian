CREATE TABLE IF NOT EXISTS workout_progression_rules (
    id VARCHAR(100) PRIMARY KEY,
    workout_plan_exercise_id VARCHAR(100) NOT NULL,
    week_number INTEGER NOT NULL,
    target_load_kg NUMERIC(8,2),
    min_reps INTEGER,
    max_reps INTEGER,
    target_rpe NUMERIC(3,1),
    target_rir INTEGER,
    progression_value NUMERIC(8,2),
    progression_strategy VARCHAR(30) NOT NULL DEFAULT 'NONE',
    notes TEXT,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(100),
    last_modified_by VARCHAR(100),
    CONSTRAINT fk_wpr_plan_exercise FOREIGN KEY (workout_plan_exercise_id) REFERENCES workout_plan_exercises(id) ON DELETE CASCADE,
    CONSTRAINT uk_wpr_exercise_week UNIQUE (workout_plan_exercise_id, week_number),
    CONSTRAINT ck_wpr_week_positive CHECK (week_number >= 1),
    CONSTRAINT ck_wpr_load_non_negative CHECK (target_load_kg IS NULL OR target_load_kg >= 0),
    CONSTRAINT ck_wpr_min_reps_positive CHECK (min_reps IS NULL OR min_reps >= 1),
    CONSTRAINT ck_wpr_max_reps_positive CHECK (max_reps IS NULL OR max_reps >= 1),
    CONSTRAINT ck_wpr_reps_range CHECK (min_reps IS NULL OR max_reps IS NULL OR min_reps <= max_reps),
    CONSTRAINT ck_wpr_rpe_range CHECK (target_rpe IS NULL OR (target_rpe >= 0 AND target_rpe <= 10)),
    CONSTRAINT ck_wpr_rir_non_negative CHECK (target_rir IS NULL OR target_rir >= 0),
    CONSTRAINT ck_wpr_progression_non_negative CHECK (progression_value IS NULL OR progression_value >= 0)
);

CREATE INDEX IF NOT EXISTS idx_wpr_exercise_week ON workout_progression_rules(workout_plan_exercise_id, week_number);
