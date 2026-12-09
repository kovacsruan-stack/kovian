-- Block 42: database-level invariants for concurrent training bookings and waitlists.

CREATE UNIQUE INDEX IF NOT EXISTS uk_training_client_booking
    ON training_client(training_id, client_id);

CREATE UNIQUE INDEX IF NOT EXISTS uk_waitlist_waiting_client
    ON session_waitlist(session_id, client_id)
    WHERE status = 'WAITING';

CREATE UNIQUE INDEX IF NOT EXISTS uk_waitlist_waiting_position
    ON session_waitlist(session_id, position)
    WHERE status = 'WAITING';

CREATE INDEX IF NOT EXISTS idx_waitlist_session_status_position
    ON session_waitlist(session_id, status, position);

CREATE OR REPLACE FUNCTION enforce_training_session_capacity()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    current_count INTEGER;
    capacity INTEGER;
    session_status VARCHAR(40);
BEGIN
    SELECT max_participants, training_status
      INTO capacity, session_status
      FROM training_sessions
     WHERE id = NEW.training_id
     FOR UPDATE;

    IF capacity IS NULL THEN
        RAISE EXCEPTION 'Training session % not found', NEW.training_id;
    END IF;

    IF session_status <> 'SCHEDULED' THEN
        RAISE EXCEPTION 'Training session % is not bookable', NEW.training_id;
    END IF;

    SELECT COUNT(*)
      INTO current_count
      FROM training_client
     WHERE training_id = NEW.training_id;

    IF current_count > capacity THEN
        RAISE EXCEPTION 'Training session % capacity exceeded', NEW.training_id;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_training_session_capacity ON training_client;

CREATE CONSTRAINT TRIGGER trg_training_session_capacity
AFTER INSERT ON training_client
DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW
EXECUTE FUNCTION enforce_training_session_capacity();

CREATE OR REPLACE FUNCTION normalize_waitlist_positions()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.status = 'WAITING' AND NEW.position IS NULL THEN
        SELECT COALESCE(MAX(position), 0) + 1
          INTO NEW.position
          FROM session_waitlist
         WHERE session_id = NEW.session_id
           AND status = 'WAITING';
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_waitlist_position_default ON session_waitlist;

CREATE TRIGGER trg_waitlist_position_default
BEFORE INSERT ON session_waitlist
FOR EACH ROW
EXECUTE FUNCTION normalize_waitlist_positions();
