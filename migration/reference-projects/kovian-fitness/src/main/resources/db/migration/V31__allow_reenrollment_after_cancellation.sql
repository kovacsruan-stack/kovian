ALTER TABLE class_enrollments
    DROP CONSTRAINT IF EXISTS uk_class_enrollment_class_client;

CREATE UNIQUE INDEX IF NOT EXISTS uk_class_enrollment_active_class_client
    ON class_enrollments (class_id, client_id)
    WHERE status = 'ACTIVE';
