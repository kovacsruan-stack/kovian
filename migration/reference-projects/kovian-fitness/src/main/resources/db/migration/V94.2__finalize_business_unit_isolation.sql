-- Finalize multi-unit data isolation for operational records.
UPDATE team_members tm SET business_unit_id=bu.id
FROM business_units bu
WHERE tm.business_unit_id IS NULL AND bu.owner_user_id=(SELECT user_id FROM trainer_profiles tp WHERE tp.id=tm.owner_trainer_id);

UPDATE client_profiles c
SET business_unit_id = COALESCE(
    (SELECT m.business_unit_id
     FROM memberships m
     WHERE m.client_id=c.id
       AND m.business_unit_id IS NOT NULL
     ORDER BY m.created_date
     LIMIT 1),
    (SELECT s.business_unit_id
     FROM training_sessions s
     JOIN training_client tc ON tc.training_id=s.id
     WHERE tc.client_id=c.id
       AND s.business_unit_id IS NOT NULL
     ORDER BY s.start_time DESC
     LIMIT 1),
    (SELECT bu.id
     FROM business_units bu
     WHERE bu.active=true
     ORDER BY bu.owner_user_id,bu.id
     LIMIT 1)
)
WHERE c.business_unit_id IS NULL;

UPDATE memberships m SET business_unit_id=c.business_unit_id
FROM client_profiles c
WHERE m.business_unit_id IS NULL
  AND c.id=m.client_id
  AND c.business_unit_id IS NOT NULL;

UPDATE memberships m
SET business_unit_id=s.business_unit_id
FROM training_sessions s
JOIN training_client tc ON tc.training_id=s.id
WHERE m.business_unit_id IS NULL
  AND tc.client_id=m.client_id
  AND s.business_unit_id IS NOT NULL;

UPDATE payments p SET business_unit_id=m.business_unit_id
FROM memberships m WHERE p.business_unit_id IS NULL AND p.membership_id=m.id;

UPDATE training_sessions s SET business_unit_id=bu.id
FROM business_units bu
WHERE s.business_unit_id IS NULL AND bu.owner_user_id=(SELECT user_id FROM trainer_profiles tp WHERE tp.id=s.trainer_id);

UPDATE growth_leads l SET business_unit_id=bu.id
FROM business_units bu
WHERE l.business_unit_id IS NULL AND bu.owner_user_id=(SELECT user_id FROM trainer_profiles tp WHERE tp.id=l.trainer_id);

UPDATE digital_products d SET business_unit_id=bu.id
FROM business_units bu
WHERE d.business_unit_id IS NULL AND bu.owner_user_id=(SELECT user_id FROM trainer_profiles tp WHERE tp.id=d.trainer_id);

UPDATE courses c SET business_unit_id=bu.id
FROM business_units bu
WHERE c.business_unit_id IS NULL AND bu.owner_user_id=(SELECT user_id FROM trainer_profiles tp WHERE tp.id=c.trainer_id);

UPDATE business_expenses e SET business_unit_id=bu.id
FROM business_units bu
WHERE e.business_unit_id IS NULL AND bu.owner_user_id=(SELECT user_id FROM trainer_profiles tp WHERE tp.id=e.trainer_id);

UPDATE sales_funnel_stages s SET business_unit_id=bu.id
FROM business_units bu
WHERE s.business_unit_id IS NULL AND bu.owner_user_id=(SELECT user_id FROM trainer_profiles tp WHERE tp.id=s.trainer_id);

UPDATE retention_alerts r SET business_unit_id=bu.id
FROM business_units bu
WHERE r.business_unit_id IS NULL AND bu.owner_user_id=(SELECT user_id FROM trainer_profiles tp WHERE tp.id=r.trainer_id);

UPDATE inventory_products i SET business_unit_id=bu.id
FROM business_units bu
WHERE i.business_unit_id IS NULL AND bu.owner_user_id=(SELECT user_id FROM trainer_profiles tp WHERE tp.id=i.trainer_id);

UPDATE client_profiles c SET business_unit_id=m.business_unit_id
FROM memberships m
WHERE c.business_unit_id IS NULL AND m.client_id=c.id AND m.business_unit_id IS NOT NULL;

DO $$
BEGIN
 IF EXISTS(SELECT 1 FROM team_members WHERE business_unit_id IS NULL) THEN RAISE EXCEPTION 'team_members without business unit'; END IF;
 IF EXISTS(SELECT 1 FROM memberships WHERE business_unit_id IS NULL) THEN RAISE EXCEPTION 'memberships without business unit'; END IF;
 IF EXISTS(SELECT 1 FROM payments WHERE business_unit_id IS NULL AND membership_id IS NOT NULL) THEN RAISE EXCEPTION 'payments without business unit'; END IF;
 IF EXISTS(SELECT 1 FROM training_sessions WHERE business_unit_id IS NULL) THEN RAISE EXCEPTION 'training_sessions without business unit'; END IF;
 IF EXISTS(SELECT 1 FROM growth_leads WHERE business_unit_id IS NULL) THEN RAISE EXCEPTION 'growth_leads without business unit'; END IF;
 IF EXISTS(SELECT 1 FROM digital_products WHERE business_unit_id IS NULL) THEN RAISE EXCEPTION 'digital_products without business unit'; END IF;
 IF EXISTS(SELECT 1 FROM courses WHERE business_unit_id IS NULL) THEN RAISE EXCEPTION 'courses without business unit'; END IF;
 IF EXISTS(SELECT 1 FROM business_expenses WHERE business_unit_id IS NULL) THEN RAISE EXCEPTION 'business_expenses without business unit'; END IF;
 IF EXISTS(SELECT 1 FROM sales_funnel_stages WHERE business_unit_id IS NULL) THEN RAISE EXCEPTION 'sales_funnel_stages without business unit'; END IF;
 IF EXISTS(SELECT 1 FROM retention_alerts WHERE business_unit_id IS NULL) THEN RAISE EXCEPTION 'retention_alerts without business unit'; END IF;
 IF EXISTS(SELECT 1 FROM inventory_products WHERE business_unit_id IS NULL) THEN RAISE EXCEPTION 'inventory_products without business unit'; END IF;
END $$;

ALTER TABLE team_members ALTER COLUMN business_unit_id SET NOT NULL;
ALTER TABLE memberships ALTER COLUMN business_unit_id SET NOT NULL;
ALTER TABLE training_sessions ALTER COLUMN business_unit_id SET NOT NULL;
ALTER TABLE growth_leads ALTER COLUMN business_unit_id SET NOT NULL;
ALTER TABLE digital_products ALTER COLUMN business_unit_id SET NOT NULL;
ALTER TABLE courses ALTER COLUMN business_unit_id SET NOT NULL;
ALTER TABLE business_expenses ALTER COLUMN business_unit_id SET NOT NULL;
ALTER TABLE sales_funnel_stages ALTER COLUMN business_unit_id SET NOT NULL;
ALTER TABLE retention_alerts ALTER COLUMN business_unit_id SET NOT NULL;
ALTER TABLE inventory_products ALTER COLUMN business_unit_id SET NOT NULL;

CREATE INDEX IF NOT EXISTS idx_team_unit_user_active ON team_members(business_unit_id,user_id,active);
CREATE INDEX IF NOT EXISTS idx_membership_unit_client_status ON memberships(business_unit_id,client_id,membership_status);
CREATE INDEX IF NOT EXISTS idx_payment_unit_status_paid ON payments(business_unit_id,payment_status,paid_at);
CREATE INDEX IF NOT EXISTS idx_session_unit_trainer_start ON training_sessions(business_unit_id,trainer_id,start_time);
