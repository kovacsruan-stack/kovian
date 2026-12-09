CREATE INDEX IF NOT EXISTS idx_prof_notification_client_created ON professional_notifications(client_id, created_date DESC);
CREATE INDEX IF NOT EXISTS idx_prof_notification_recipient_type_created ON professional_notifications(recipient_user_id, type, created_date DESC);
