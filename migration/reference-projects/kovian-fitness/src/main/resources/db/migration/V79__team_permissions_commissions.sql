-- Team management, permissions and commission ledger.
CREATE TABLE IF NOT EXISTS team_commission_entries (
 id VARCHAR(36) PRIMARY KEY,
 team_member_id VARCHAR(36) NOT NULL REFERENCES team_members(id) ON DELETE CASCADE,
 base_amount NUMERIC(12,2) NOT NULL,
 rate NUMERIC(6,3),
 amount NUMERIC(12,2) NOT NULL,
 source_type VARCHAR(60) NOT NULL,
 source_id VARCHAR(180),
 status VARCHAR(20) NOT NULL DEFAULT 'ACCRUED',
 paid_at TIMESTAMP,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT ck_commission_base_nonnegative CHECK (base_amount>=0),
 CONSTRAINT ck_commission_rate CHECK (rate IS NULL OR rate BETWEEN 0 AND 100),
 CONSTRAINT ck_commission_amount_nonnegative CHECK (amount>=0),
 CONSTRAINT ck_commission_status CHECK (status IN ('ACCRUED','PAID','CANCELLED'))
);

DO $$
BEGIN
 IF EXISTS(SELECT 1 FROM team_commission_entries WHERE paid_at IS NOT NULL AND status<>'PAID') THEN RAISE EXCEPTION 'Invalid paid commission state'; END IF;
 IF EXISTS(SELECT 1 FROM team_commission_entries WHERE status='PAID' AND paid_at IS NULL) THEN RAISE EXCEPTION 'Paid commission without timestamp'; END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_team_commission_source
 ON team_commission_entries(team_member_id,source_type,source_id)
 WHERE source_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_team_commission_member_status
 ON team_commission_entries(team_member_id,status,created_date DESC);

CREATE INDEX IF NOT EXISTS idx_team_commission_owner_status
 ON team_commission_entries(team_member_id,status);

CREATE INDEX IF NOT EXISTS idx_team_members_user_active
 ON team_members(user_id,active);

CREATE INDEX IF NOT EXISTS idx_team_roles_trainer
 ON team_roles_permissions(trainer_id,role_name);
