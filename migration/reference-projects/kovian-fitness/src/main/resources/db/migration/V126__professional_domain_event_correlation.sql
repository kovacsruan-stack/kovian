ALTER TABLE professional_event_outbox ADD COLUMN IF NOT EXISTS correlation_id VARCHAR(120);
CREATE INDEX IF NOT EXISTS idx_event_outbox_correlation ON professional_event_outbox(correlation_id);
CREATE INDEX IF NOT EXISTS idx_event_outbox_event_status_created ON professional_event_outbox(event_type,status,created_date DESC);
