DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM training_sessions
        WHERE training_class_id IS NOT NULL
        GROUP BY training_class_id, start_time
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'training_sessions contains duplicate class/start_time rows; resolve duplicates before enforcing uniqueness';
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uk_training_session_class_start
    ON training_sessions (training_class_id, start_time)
    WHERE training_class_id IS NOT NULL;
