-- Team and commission integrity.
DO $$
BEGIN
 IF EXISTS(SELECT 1 FROM team_roles_permissions WHERE btrim(role_name)='' OR jsonb_typeof(permissions)<>'object')
 THEN RAISE EXCEPTION 'Invalid team role'; END IF;
 IF EXISTS(SELECT 1 FROM team_members WHERE commission_rate IS NOT NULL AND (commission_rate<0 OR commission_rate>100))
 THEN RAISE EXCEPTION 'Invalid commission rate'; END IF;
 IF EXISTS(SELECT 1 FROM team_commission_entries WHERE amount<>ROUND(amount,2) OR base_amount<>ROUND(base_amount,2))
 THEN RAISE EXCEPTION 'Invalid commission precision'; END IF;
END $$;

ALTER TABLE team_roles_permissions ADD CONSTRAINT ck_team_role_name_not_blank CHECK (btrim(role_name)<>'') NOT VALID;
ALTER TABLE team_roles_permissions VALIDATE CONSTRAINT ck_team_role_name_not_blank;

ALTER TABLE team_commission_entries ADD CONSTRAINT ck_commission_paid_consistency
 CHECK ((status='PAID' AND paid_at IS NOT NULL) OR (status<>'PAID' AND paid_at IS NULL)) NOT VALID;
ALTER TABLE team_commission_entries VALIDATE CONSTRAINT ck_commission_paid_consistency;

CREATE UNIQUE INDEX IF NOT EXISTS uq_team_role_name_ci
 ON team_roles_permissions(trainer_id,lower(role_name));

CREATE INDEX IF NOT EXISTS idx_team_members_owner_role_active
 ON team_members(owner_trainer_id,role_id,active);
