DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM session_waitlist
        WHERE status = 'WAITING'
        GROUP BY session_id, position
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'session_waitlist contains duplicate WAITING positions; resolve duplicates before enforcing the partial unique index';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM session_waitlist
        WHERE status = 'WAITING'
        GROUP BY session_id, client_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'session_waitlist contains duplicate WAITING client entries; resolve duplicates before enforcing the partial unique index';
    END IF;
END $$;

ALTER TABLE session_waitlist
    DROP CONSTRAINT IF EXISTS uk_waitlist_session_client,
    DROP CONSTRAINT IF EXISTS uk_waitlist_session_position;

CREATE UNIQUE INDEX IF NOT EXISTS uk_waitlist_waiting_session_client
    ON session_waitlist (session_id, client_id)
    WHERE status = 'WAITING';

CREATE UNIQUE INDEX IF NOT EXISTS uk_waitlist_waiting_session_position
    ON session_waitlist (session_id, position)
    WHERE status = 'WAITING';
