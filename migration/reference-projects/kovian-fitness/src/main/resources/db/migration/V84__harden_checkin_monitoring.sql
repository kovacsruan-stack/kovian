-- Daily check-in uniqueness and monitoring indexes.
DO $$
BEGIN
 IF EXISTS(SELECT 1 FROM client_checkins WHERE checkin_date IS NULL) THEN RAISE EXCEPTION 'Invalid checkin date'; END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_client_checkin_day
 ON client_checkins(client_id,checkin_date);

CREATE INDEX IF NOT EXISTS idx_checkins_client_recent
 ON client_checkins(client_id,checkin_date DESC);

CREATE INDEX IF NOT EXISTS idx_retention_alerts_client_open
 ON retention_alerts(client_id,resolved,created_date DESC);
