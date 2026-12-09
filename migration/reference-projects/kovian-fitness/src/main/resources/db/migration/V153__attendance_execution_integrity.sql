-- Block 43: harden attendance/check-in and workout execution integrity.

-- A client can only have one active/paused execution for the same assigned
-- workout slot. Completed/abandoned executions remain as historical records.
CREATE UNIQUE INDEX IF NOT EXISTS uq_wes_open_assignment_slot
    ON workout_execution_sessions (client_workout_plan_id, week_number, session_number)
    WHERE status IN ('ACTIVE', 'PAUSED');

-- Defensive database rule: attendance is only valid for a client that is
-- actually booked into the training session. The application already enforces
-- this; the trigger closes the direct-DB/bypass path as well.
CREATE OR REPLACE FUNCTION enforce_attendance_requires_booking()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM training_client tc
        WHERE tc.training_id = NEW.session_id
          AND tc.client_id = NEW.client_id
    ) THEN
        RAISE EXCEPTION 'Cannot create attendance for a client without a booking';
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_attendance_requires_booking ON attendances;

CREATE CONSTRAINT TRIGGER trg_attendance_requires_booking
AFTER INSERT ON attendances
DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW
EXECUTE FUNCTION enforce_attendance_requires_booking();

-- Keep execution lifecycle states internally consistent at the database
-- boundary, regardless of whether the write came from the API or another
-- trusted process.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM workout_execution_sessions
        WHERE (status IN ('ACTIVE', 'PAUSED') AND completed_at IS NOT NULL)
           OR (status IN ('COMPLETED', 'ABANDONED') AND completed_at IS NULL)
           OR elapsed_seconds < 0
    ) THEN
        RAISE EXCEPTION 'Existing workout execution sessions violate lifecycle integrity';
    END IF;
END $$;

ALTER TABLE workout_execution_sessions
    DROP CONSTRAINT IF EXISTS ck_wes_lifecycle_consistency;

ALTER TABLE workout_execution_sessions
    ADD CONSTRAINT ck_wes_lifecycle_consistency
    CHECK (
        (status IN ('ACTIVE', 'PAUSED') AND completed_at IS NULL)
        OR
        (status IN ('COMPLETED', 'ABANDONED') AND completed_at IS NOT NULL)
    );
