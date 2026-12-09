-- Dashboard analytics query support.
-- These indexes target the exact predicates used by the admin/trainer dashboards.
CREATE INDEX IF NOT EXISTS idx_attendance_created_date
    ON attendances (created_date DESC);

CREATE INDEX IF NOT EXISTS idx_attendance_session_client
    ON attendances (session_id, client_id);

CREATE INDEX IF NOT EXISTS idx_payments_paid_created_date
    ON payments (created_date DESC)
    WHERE payment_status = 'PAID';

CREATE INDEX IF NOT EXISTS idx_training_sessions_trainer_status_end
    ON training_sessions (trainer_id, training_status, end_time DESC);

CREATE INDEX IF NOT EXISTS idx_training_client_training_client
    ON training_client (training_id, client_id);
