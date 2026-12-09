-- Harden training engine and AI generation audit.
DO $$
BEGIN
 IF EXISTS(SELECT 1 FROM workout_plans WHERE duration_weeks IS NOT NULL AND (duration_weeks < 1 OR duration_weeks > 104)) THEN RAISE EXCEPTION 'Invalid workout plan duration'; END IF;
 IF EXISTS(SELECT 1 FROM workout_plans WHERE sessions_per_week IS NOT NULL AND (sessions_per_week < 1 OR sessions_per_week > 14)) THEN RAISE EXCEPTION 'Invalid workout plan sessions per week'; END IF;
 IF EXISTS(SELECT 1 FROM workout_plan_exercises WHERE day_number < 1 OR order_index < 0) THEN RAISE EXCEPTION 'Invalid workout exercise ordering'; END IF;
END $$;

ALTER TABLE workout_plans ADD CONSTRAINT ck_workout_duration_range CHECK (duration_weeks IS NULL OR duration_weeks BETWEEN 1 AND 104) NOT VALID;
ALTER TABLE workout_plans VALIDATE CONSTRAINT ck_workout_duration_range;
ALTER TABLE workout_plans ADD CONSTRAINT ck_workout_sessions_range CHECK (sessions_per_week IS NULL OR sessions_per_week BETWEEN 1 AND 14) NOT VALID;
ALTER TABLE workout_plans VALIDATE CONSTRAINT ck_workout_sessions_range;
ALTER TABLE workout_plan_exercises ADD CONSTRAINT ck_wpe_day_positive CHECK (day_number >= 1) NOT VALID;
ALTER TABLE workout_plan_exercises VALIDATE CONSTRAINT ck_wpe_day_positive;
ALTER TABLE workout_plan_exercises ADD CONSTRAINT ck_wpe_order_non_negative CHECK (order_index >= 0) NOT VALID;
ALTER TABLE workout_plan_exercises VALIDATE CONSTRAINT ck_wpe_order_non_negative;

CREATE INDEX IF NOT EXISTS idx_workout_plan_exercise_plan_day_order ON workout_plan_exercises(workout_plan_id,day_number,order_index);
CREATE INDEX IF NOT EXISTS idx_workout_assignment_client_status_dates ON client_workout_plans(client_id,status,start_date,end_date);
CREATE INDEX IF NOT EXISTS idx_workout_logs_assignment_date ON workout_logs(client_workout_plan_id,created_date DESC);

CREATE TABLE IF NOT EXISTS ai_generation_records (
 id VARCHAR(36) PRIMARY KEY,
 user_id VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 client_id VARCHAR(36) REFERENCES client_profiles(id) ON DELETE SET NULL,
 generation_type VARCHAR(60) NOT NULL,
 model VARCHAR(120),
 input_context TEXT,
 output_content TEXT NOT NULL,
 generated_by_ai BOOLEAN NOT NULL DEFAULT TRUE,
 reviewed BOOLEAN NOT NULL DEFAULT FALSE,
 applied_plan_id VARCHAR(36) REFERENCES workout_plans(id) ON DELETE SET NULL,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ai_generation_user_date ON ai_generation_records(user_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_ai_generation_client_date ON ai_generation_records(client_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_ai_generation_type_date ON ai_generation_records(generation_type,created_date DESC);
