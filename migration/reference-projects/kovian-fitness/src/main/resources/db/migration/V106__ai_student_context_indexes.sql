CREATE INDEX IF NOT EXISTS idx_fitness_assessments_client_date ON fitness_assessments(client_id,assessment_date DESC);
CREATE INDEX IF NOT EXISTS idx_body_measurements_client_date ON body_measurements(client_id,measurement_date DESC);
CREATE INDEX IF NOT EXISTS idx_goals_client_status_date ON goals(client_id,status,start_date DESC);
CREATE INDEX IF NOT EXISTS idx_meal_plans_client_date ON meal_plans(client_id,plan_date DESC);
CREATE INDEX IF NOT EXISTS idx_workout_logs_created_date_exercise ON workout_logs(created_by,workout_date DESC,exercise_id);
CREATE INDEX IF NOT EXISTS idx_workout_feedback_client_date ON workout_feedbacks(client_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_retention_alerts_client_resolved ON retention_alerts(client_id,resolved,created_date DESC);