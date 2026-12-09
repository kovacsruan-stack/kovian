ALTER TABLE training_sessions
    ADD COLUMN IF NOT EXISTS training_class_id VARCHAR(255);

CREATE INDEX IF NOT EXISTS idx_session_class_start
    ON training_sessions (training_class_id, start_time);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM information_schema.table_constraints
        WHERE constraint_name = 'fk_training_sessions_training_class'
          AND table_name = 'training_sessions'
    ) THEN
        ALTER TABLE training_sessions
            ADD CONSTRAINT fk_training_sessions_training_class
            FOREIGN KEY (training_class_id)
            REFERENCES training_classes(id);
    END IF;
END $$;
