DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM commercial_plans WHERE trainer_id IS NULL) THEN
        RAISE EXCEPTION 'commercial_plans contains rows without trainer_id; resolve ownership before enforcing NOT NULL';
    END IF;
END $$;

ALTER TABLE commercial_plans
    ALTER COLUMN trainer_id SET NOT NULL;

-- Historical seed data may contain multiple ACTIVE memberships for one client.
-- Preserve the newest membership and close older duplicates before enforcing the invariant.
WITH ranked AS (
    SELECT id, ROW_NUMBER() OVER (PARTITION BY client_id ORDER BY created_date DESC, id DESC) AS rn
    FROM memberships
    WHERE membership_status = 'ACTIVE'
)
UPDATE memberships m
SET membership_status = 'EXPIRED', last_modified_date = CURRENT_TIMESTAMP, last_modified_by = 'SYSTEM'
FROM ranked r
WHERE m.id = r.id AND r.rn > 1;

CREATE UNIQUE INDEX IF NOT EXISTS uk_memberships_one_active_client
    ON memberships (client_id)
    WHERE membership_status = 'ACTIVE';

CREATE UNIQUE INDEX IF NOT EXISTS uk_attendance_client_session
    ON attendances (client_id, session_id);

CREATE UNIQUE INDEX IF NOT EXISTS uk_waitlist_active_client_session
    ON session_waitlist (session_id, client_id)
    WHERE status IN ('WAITING', 'PROMOTED');
