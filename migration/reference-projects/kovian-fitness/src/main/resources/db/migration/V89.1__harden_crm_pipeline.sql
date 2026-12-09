-- CRM pipeline invariants and deterministic ordering.
DO $$
BEGIN
 IF EXISTS(SELECT 1 FROM sales_funnel_stages WHERE btrim(name)='' OR position<0 OR probability IS NOT NULL AND (probability<0 OR probability>100))
 THEN RAISE EXCEPTION 'Invalid CRM stage'; END IF;
 IF EXISTS(SELECT 1 FROM lead_stage_history h WHERE h.exited_at IS NOT NULL AND h.exited_at<h.entered_at)
 THEN RAISE EXCEPTION 'Invalid lead stage history'; END IF;
END $$;

ALTER TABLE sales_funnel_stages ADD CONSTRAINT ck_sales_stage_name_not_blank CHECK (btrim(name)<>'') NOT VALID;
ALTER TABLE sales_funnel_stages VALIDATE CONSTRAINT ck_sales_stage_name_not_blank;

ALTER TABLE lead_stage_history ADD CONSTRAINT ck_lead_stage_history_dates CHECK (exited_at IS NULL OR exited_at>=entered_at) NOT VALID;
ALTER TABLE lead_stage_history VALIDATE CONSTRAINT ck_lead_stage_history_dates;

CREATE UNIQUE INDEX IF NOT EXISTS uq_sales_stage_trainer_name
 ON sales_funnel_stages(trainer_id,lower(name));

CREATE INDEX IF NOT EXISTS idx_lead_stage_history_stage
 ON lead_stage_history(stage_id,entered_at DESC);

CREATE INDEX IF NOT EXISTS idx_growth_leads_trainer_status_date
 ON growth_leads(trainer_id,status,created_date DESC);
