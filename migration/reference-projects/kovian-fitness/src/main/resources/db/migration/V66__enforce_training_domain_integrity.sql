-- Training domain integrity hardening.
-- Service validation remains responsible for business rules; these checks make
-- the core temporal/capacity invariants impossible to bypass concurrently.

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM training_sessions
        WHERE max_participants IS NULL OR max_participants <= 0
    ) THEN
        RAISE EXCEPTION 'training_sessions contains invalid max_participants values; resolve them before enforcing the constraint';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM training_sessions
        WHERE end_time <= start_time
    ) THEN
        RAISE EXCEPTION 'training_sessions contains invalid start/end times; resolve them before enforcing the constraint';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM session_waitlist
        WHERE position IS NULL OR position < 0
    ) THEN
        RAISE EXCEPTION 'session_waitlist contains invalid positions; resolve them before enforcing the constraint';
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'ck_training_sessions_max_participants_positive'
    ) THEN
        ALTER TABLE training_sessions
            ADD CONSTRAINT ck_training_sessions_max_participants_positive
            CHECK (max_participants > 0);
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'ck_training_sessions_time_order'
    ) THEN
        ALTER TABLE training_sessions
            ADD CONSTRAINT ck_training_sessions_time_order
            CHECK (end_time > start_time);
    END IF;

    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'ck_session_waitlist_position_nonnegative'
    ) THEN
        ALTER TABLE session_waitlist
            ADD CONSTRAINT ck_session_waitlist_position_nonnegative
            CHECK (position >= 0);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_training_sessions_trainer_start_status
    ON training_sessions (trainer_id, start_time, training_status);

CREATE INDEX IF NOT EXISTS idx_training_sessions_class_start
    ON training_sessions (training_class_id, start_time);

CREATE INDEX IF NOT EXISTS idx_session_waitlist_session_status_position
    ON session_waitlist (session_id, status, position);
