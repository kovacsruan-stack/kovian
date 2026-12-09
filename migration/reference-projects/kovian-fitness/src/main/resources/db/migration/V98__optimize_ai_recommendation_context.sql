CREATE INDEX IF NOT EXISTS idx_ai_generation_user_created ON ai_generation_records(user_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_feedback_client_created ON workout_feedbacks(client_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_checkins_client_date ON client_checkins(client_id,checkin_date DESC);
CREATE INDEX IF NOT EXISTS idx_workout_logs_created_date ON workout_logs(created_by,workout_date DESC);
CREATE INDEX IF NOT EXISTS idx_retention_alert_client_open ON retention_alerts(client_id,resolved,created_date DESC);
