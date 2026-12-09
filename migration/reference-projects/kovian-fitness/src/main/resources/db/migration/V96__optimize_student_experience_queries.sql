CREATE INDEX IF NOT EXISTS idx_workout_logs_created_by_date ON workout_logs(created_by,workout_date DESC);
CREATE INDEX IF NOT EXISTS idx_training_client_client_training ON training_client(client_id,training_id);
CREATE INDEX IF NOT EXISTS idx_retention_client_resolved_created ON retention_alerts(client_id,resolved,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_running_plan_client_created ON running_plans(client_id,created_date DESC);
