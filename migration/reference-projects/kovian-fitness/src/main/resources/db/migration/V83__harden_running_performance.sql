-- Running performance workflow invariants.
DO $$
BEGIN
 IF EXISTS(SELECT 1 FROM running_sessions WHERE completed=true AND (distance_km IS NULL AND duration_seconds IS NULL)) THEN RAISE EXCEPTION 'Completed running session without result'; END IF;
 IF EXISTS(SELECT 1 FROM wearable_metrics WHERE value <> value) THEN RAISE EXCEPTION 'Invalid wearable metric value'; END IF;
END $$;

ALTER TABLE running_sessions ADD CONSTRAINT ck_completed_running_result
 CHECK (completed=false OR distance_km IS NOT NULL OR duration_seconds IS NOT NULL) NOT VALID;
ALTER TABLE running_sessions VALIDATE CONSTRAINT ck_completed_running_result;

CREATE UNIQUE INDEX IF NOT EXISTS uq_wearable_metric_external
 ON wearable_metrics(user_id,provider,external_id)
 WHERE external_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_running_completed_plan_date
 ON running_sessions(plan_id,completed,scheduled_date DESC);

CREATE INDEX IF NOT EXISTS idx_wearable_metrics_type_date
 ON wearable_metrics(user_id,metric_type,measured_at DESC);
