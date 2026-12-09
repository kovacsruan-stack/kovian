ALTER TABLE professional_follow_ups ADD COLUMN IF NOT EXISTS last_due_notification_date DATE;
CREATE INDEX IF NOT EXISTS idx_followup_due_notification ON professional_follow_ups(status,due_date,last_due_notification_date,assigned_to);
