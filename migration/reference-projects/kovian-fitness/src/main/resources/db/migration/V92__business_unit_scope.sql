-- Multi-unit operational scope.
CREATE TABLE IF NOT EXISTS business_units (
 id VARCHAR(36) PRIMARY KEY,
 owner_user_id VARCHAR(36) NOT NULL REFERENCES users(id),
 name VARCHAR(180) NOT NULL,
 timezone VARCHAR(80) NOT NULL DEFAULT 'America/Sao_Paulo',
 active BOOLEAN NOT NULL DEFAULT TRUE,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_business_unit_owner_name_ci ON business_units(owner_user_id,lower(name));
CREATE INDEX IF NOT EXISTS idx_business_units_owner_active ON business_units(owner_user_id,active);

INSERT INTO business_units(id,owner_user_id,user_id,name,timezone,active)
SELECT md5(tp.user_id || clock_timestamp()::text),tp.user_id,tp.user_id,'Unidade principal','America/Sao_Paulo',true
FROM trainer_profiles tp
WHERE tp.active=true
AND NOT EXISTS(SELECT 1 FROM business_units b WHERE b.owner_user_id=tp.user_id);

ALTER TABLE team_members ADD COLUMN IF NOT EXISTS business_unit_id VARCHAR(36);
ALTER TABLE client_profiles ADD COLUMN IF NOT EXISTS business_unit_id VARCHAR(36);
ALTER TABLE memberships ADD COLUMN IF NOT EXISTS business_unit_id VARCHAR(36);
ALTER TABLE payments ADD COLUMN IF NOT EXISTS business_unit_id VARCHAR(36);
ALTER TABLE training_sessions ADD COLUMN IF NOT EXISTS business_unit_id VARCHAR(36);
ALTER TABLE growth_leads ADD COLUMN IF NOT EXISTS business_unit_id VARCHAR(36);
ALTER TABLE digital_products ADD COLUMN IF NOT EXISTS business_unit_id VARCHAR(36);
ALTER TABLE courses ADD COLUMN IF NOT EXISTS business_unit_id VARCHAR(36);
ALTER TABLE business_expenses ADD COLUMN IF NOT EXISTS business_unit_id VARCHAR(36);
ALTER TABLE inventory_products ADD COLUMN IF NOT EXISTS business_unit_id VARCHAR(36);
ALTER TABLE sales_funnel_stages ADD COLUMN IF NOT EXISTS business_unit_id VARCHAR(36);
ALTER TABLE retention_alerts ADD COLUMN IF NOT EXISTS business_unit_id VARCHAR(36);

UPDATE team_members m SET business_unit_id=b.id FROM business_units b WHERE m.business_unit_id IS NULL AND b.owner_user_id=(SELECT user_id FROM trainer_profiles WHERE id=m.owner_trainer_id);
UPDATE training_sessions s SET business_unit_id=b.id FROM business_units b WHERE s.business_unit_id IS NULL AND b.owner_user_id=(SELECT user_id FROM trainer_profiles WHERE id=s.trainer_id);
UPDATE growth_leads l SET business_unit_id=b.id FROM business_units b WHERE l.business_unit_id IS NULL AND b.owner_user_id=(SELECT user_id FROM trainer_profiles WHERE id=l.trainer_id);
UPDATE digital_products d SET business_unit_id=b.id FROM business_units b WHERE d.business_unit_id IS NULL AND b.owner_user_id=(SELECT user_id FROM trainer_profiles WHERE id=d.trainer_id);
UPDATE courses c SET business_unit_id=b.id FROM business_units b WHERE c.business_unit_id IS NULL AND b.owner_user_id=(SELECT user_id FROM trainer_profiles WHERE id=c.trainer_id);
UPDATE business_expenses e SET business_unit_id=b.id FROM business_units b WHERE e.business_unit_id IS NULL AND b.owner_user_id=(SELECT user_id FROM trainer_profiles WHERE id=e.trainer_id);
UPDATE sales_funnel_stages s SET business_unit_id=b.id FROM business_units b WHERE s.business_unit_id IS NULL AND b.owner_user_id=(SELECT user_id FROM trainer_profiles WHERE id=s.trainer_id);
UPDATE retention_alerts r SET business_unit_id=b.id FROM business_units b WHERE r.business_unit_id IS NULL AND b.owner_user_id=(SELECT user_id FROM trainer_profiles WHERE id=r.trainer_id);
UPDATE inventory_products i SET business_unit_id=b.id FROM business_units b WHERE i.business_unit_id IS NULL AND b.owner_user_id=(SELECT user_id FROM trainer_profiles WHERE id=i.trainer_id);
UPDATE payments p SET business_unit_id=m.business_unit_id FROM memberships m WHERE p.business_unit_id IS NULL AND p.membership_id=m.id;
UPDATE client_profiles c SET business_unit_id=(SELECT m.business_unit_id FROM memberships m WHERE m.client_id=c.id AND m.business_unit_id IS NOT NULL ORDER BY m.created_date LIMIT 1) WHERE c.business_unit_id IS NULL;
UPDATE client_profiles c SET business_unit_id=(SELECT s.business_unit_id FROM training_sessions s JOIN training_client tc ON tc.training_id=s.id WHERE tc.client_id=c.id AND s.business_unit_id IS NOT NULL ORDER BY s.start_time DESC LIMIT 1) WHERE c.business_unit_id IS NULL;

DO $$ BEGIN
 IF NOT EXISTS(SELECT 1 FROM pg_constraint WHERE conname='fk_team_member_business_unit') THEN ALTER TABLE team_members ADD CONSTRAINT fk_team_member_business_unit FOREIGN KEY(business_unit_id) REFERENCES business_units(id) ON DELETE SET NULL; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_constraint WHERE conname='fk_client_business_unit') THEN ALTER TABLE client_profiles ADD CONSTRAINT fk_client_business_unit FOREIGN KEY(business_unit_id) REFERENCES business_units(id) ON DELETE SET NULL; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_constraint WHERE conname='fk_membership_business_unit') THEN ALTER TABLE memberships ADD CONSTRAINT fk_membership_business_unit FOREIGN KEY(business_unit_id) REFERENCES business_units(id) ON DELETE SET NULL; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_constraint WHERE conname='fk_payment_business_unit') THEN ALTER TABLE payments ADD CONSTRAINT fk_payment_business_unit FOREIGN KEY(business_unit_id) REFERENCES business_units(id) ON DELETE SET NULL; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_constraint WHERE conname='fk_session_business_unit') THEN ALTER TABLE training_sessions ADD CONSTRAINT fk_session_business_unit FOREIGN KEY(business_unit_id) REFERENCES business_units(id) ON DELETE SET NULL; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_constraint WHERE conname='fk_lead_business_unit') THEN ALTER TABLE growth_leads ADD CONSTRAINT fk_lead_business_unit FOREIGN KEY(business_unit_id) REFERENCES business_units(id) ON DELETE SET NULL; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_constraint WHERE conname='fk_product_business_unit') THEN ALTER TABLE digital_products ADD CONSTRAINT fk_product_business_unit FOREIGN KEY(business_unit_id) REFERENCES business_units(id) ON DELETE SET NULL; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_constraint WHERE conname='fk_course_business_unit') THEN ALTER TABLE courses ADD CONSTRAINT fk_course_business_unit FOREIGN KEY(business_unit_id) REFERENCES business_units(id) ON DELETE SET NULL; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_constraint WHERE conname='fk_expense_business_unit') THEN ALTER TABLE business_expenses ADD CONSTRAINT fk_expense_business_unit FOREIGN KEY(business_unit_id) REFERENCES business_units(id) ON DELETE SET NULL; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_constraint WHERE conname='fk_sales_stage_business_unit') THEN ALTER TABLE sales_funnel_stages ADD CONSTRAINT fk_sales_stage_business_unit FOREIGN KEY(business_unit_id) REFERENCES business_units(id) ON DELETE SET NULL; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_constraint WHERE conname='fk_retention_business_unit') THEN ALTER TABLE retention_alerts ADD CONSTRAINT fk_retention_business_unit FOREIGN KEY(business_unit_id) REFERENCES business_units(id) ON DELETE SET NULL; END IF;
 IF NOT EXISTS(SELECT 1 FROM pg_constraint WHERE conname='fk_inventory_business_unit') THEN ALTER TABLE inventory_products ADD CONSTRAINT fk_inventory_business_unit FOREIGN KEY(business_unit_id) REFERENCES business_units(id) ON DELETE SET NULL; END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_client_business_unit ON client_profiles(business_unit_id,active);
CREATE INDEX IF NOT EXISTS idx_membership_business_unit ON memberships(business_unit_id,membership_status);
CREATE INDEX IF NOT EXISTS idx_payment_business_unit ON payments(business_unit_id,payment_status);
CREATE INDEX IF NOT EXISTS idx_session_business_unit ON training_sessions(business_unit_id,start_time);
CREATE INDEX IF NOT EXISTS idx_lead_business_unit ON growth_leads(business_unit_id,status);
CREATE INDEX IF NOT EXISTS idx_product_business_unit ON digital_products(business_unit_id,active);
CREATE INDEX IF NOT EXISTS idx_expense_business_unit ON business_expenses(business_unit_id,status,due_date);
CREATE INDEX IF NOT EXISTS idx_sales_stage_business_unit ON sales_funnel_stages(business_unit_id,position);
CREATE INDEX IF NOT EXISTS idx_retention_business_unit ON retention_alerts(business_unit_id,resolved,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_inventory_business_unit ON inventory_products(business_unit_id,active);
