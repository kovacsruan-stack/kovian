-- CRM and retention workflow invariants.
DO $$
BEGIN
 IF EXISTS (SELECT 1 FROM growth_leads WHERE name IS NULL OR btrim(name)='') THEN RAISE EXCEPTION 'Invalid lead name'; END IF;
 IF EXISTS (SELECT 1 FROM growth_leads WHERE estimated_value IS NOT NULL AND estimated_value<0) THEN RAISE EXCEPTION 'Invalid lead value'; END IF;
 IF EXISTS (SELECT 1 FROM retention_alerts WHERE score IS NOT NULL AND (score<0 OR score>100)) THEN RAISE EXCEPTION 'Invalid retention score'; END IF;
 IF EXISTS (SELECT 1 FROM retention_alerts WHERE resolved=true AND resolved_at IS NULL) THEN RAISE EXCEPTION 'Resolved retention alert without timestamp'; END IF;
 IF EXISTS (SELECT 1 FROM retention_alerts WHERE resolved=false AND resolved_at IS NOT NULL) THEN RAISE EXCEPTION 'Open retention alert with timestamp'; END IF;
 IF EXISTS (
   SELECT 1 FROM retention_alerts WHERE resolved=false
   GROUP BY trainer_id,client_id,alert_type HAVING COUNT(*)>1
 ) THEN RAISE EXCEPTION 'Duplicate open retention alerts'; END IF;
END $$;

ALTER TABLE growth_leads ADD CONSTRAINT ck_growth_lead_name_not_blank CHECK (btrim(name)<>'') NOT VALID;
ALTER TABLE growth_leads VALIDATE CONSTRAINT ck_growth_lead_name_not_blank;
ALTER TABLE growth_leads ADD CONSTRAINT ck_growth_lead_estimated_value CHECK (estimated_value IS NULL OR estimated_value>=0) NOT VALID;
ALTER TABLE growth_leads VALIDATE CONSTRAINT ck_growth_lead_estimated_value;

ALTER TABLE retention_alerts ADD CONSTRAINT ck_retention_resolved_consistency CHECK ((resolved=true AND resolved_at IS NOT NULL) OR (resolved=false AND resolved_at IS NULL)) NOT VALID;
ALTER TABLE retention_alerts VALIDATE CONSTRAINT ck_retention_resolved_consistency;

CREATE UNIQUE INDEX IF NOT EXISTS uq_open_retention_alert_client_type
 ON retention_alerts(trainer_id,client_id,alert_type)
 WHERE resolved=false;

CREATE INDEX IF NOT EXISTS idx_lead_stage_history_open
 ON lead_stage_history(lead_id,entered_at DESC)
 WHERE exited_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_growth_leads_next_action
 ON growth_leads(trainer_id,next_action_at,id);
