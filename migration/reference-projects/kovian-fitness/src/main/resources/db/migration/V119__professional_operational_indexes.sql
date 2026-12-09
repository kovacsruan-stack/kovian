CREATE INDEX IF NOT EXISTS idx_followup_due_assigned ON professional_follow_ups(status, due_date, assigned_to) WHERE due_date IS NOT NULL AND assigned_to IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_followup_client_status_due ON professional_follow_ups(client_id, status, due_date);
CREATE INDEX IF NOT EXISTS idx_notification_recipient_unread_date ON professional_notifications(recipient_user_id, read_at, created_date DESC);
CREATE INDEX IF NOT EXISTS idx_copilot_client_created ON professional_copilot_interactions(client_id, created_date DESC);
