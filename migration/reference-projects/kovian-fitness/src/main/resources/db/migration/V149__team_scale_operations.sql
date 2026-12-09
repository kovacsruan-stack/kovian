CREATE TABLE IF NOT EXISTS team_member_capacity (
 id VARCHAR(36) PRIMARY KEY, team_member_id VARCHAR(36) NOT NULL REFERENCES team_members(id) ON DELETE CASCADE,
 max_active_clients INTEGER NOT NULL DEFAULT 30, max_sessions_week INTEGER NOT NULL DEFAULT 40,
 max_queue_items INTEGER NOT NULL DEFAULT 20, updated_by VARCHAR(36), updated_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(team_member_id), CHECK(max_active_clients>=0), CHECK(max_sessions_week>=0), CHECK(max_queue_items>=0)
);
CREATE TABLE IF NOT EXISTS team_service_queue (
 id VARCHAR(36) PRIMARY KEY, business_unit_id VARCHAR(36) NOT NULL REFERENCES business_units(id) ON DELETE CASCADE,
 client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
 assigned_member_id VARCHAR(36) REFERENCES team_members(id) ON DELETE SET NULL,
 queue_type VARCHAR(40) NOT NULL DEFAULT 'ATTENTION', priority INTEGER NOT NULL DEFAULT 3,
 status VARCHAR(20) NOT NULL DEFAULT 'WAITING', reason VARCHAR(500), due_at TIMESTAMP,
 created_by VARCHAR(36), assigned_at TIMESTAMP, resolved_at TIMESTAMP, created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK(priority BETWEEN 1 AND 5), CHECK(status IN ('WAITING','ASSIGNED','RESOLVED','CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_team_queue_unit_status ON team_service_queue(business_unit_id,status,priority,due_at,created_date);
CREATE INDEX IF NOT EXISTS idx_team_queue_assignee ON team_service_queue(assigned_member_id,status,priority);

CREATE TABLE IF NOT EXISTS team_delegations (
 id VARCHAR(36) PRIMARY KEY, business_unit_id VARCHAR(36) NOT NULL REFERENCES business_units(id) ON DELETE CASCADE,
 delegator_member_id VARCHAR(36) NOT NULL REFERENCES team_members(id) ON DELETE CASCADE,
 delegate_member_id VARCHAR(36) NOT NULL REFERENCES team_members(id) ON DELETE CASCADE,
 permission_key VARCHAR(100) NOT NULL, starts_at TIMESTAMP NOT NULL, ends_at TIMESTAMP,
 active BOOLEAN NOT NULL DEFAULT TRUE, reason VARCHAR(500), created_by VARCHAR(36), created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK(delegator_member_id<>delegate_member_id), CHECK(ends_at IS NULL OR ends_at>starts_at)
);
CREATE INDEX IF NOT EXISTS idx_team_delegations_active ON team_delegations(business_unit_id,delegate_member_id,permission_key,active,starts_at,ends_at);

CREATE TABLE IF NOT EXISTS team_performance_goals (
 id VARCHAR(36) PRIMARY KEY, business_unit_id VARCHAR(36) NOT NULL REFERENCES business_units(id) ON DELETE CASCADE,
 team_member_id VARCHAR(36) NOT NULL REFERENCES team_members(id) ON DELETE CASCADE,
 metric_key VARCHAR(50) NOT NULL, target_value NUMERIC(14,2) NOT NULL,
 period_start DATE NOT NULL, period_end DATE NOT NULL, active BOOLEAN NOT NULL DEFAULT TRUE,
 created_by VARCHAR(36), created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK(target_value>=0), CHECK(period_end>=period_start)
);
CREATE INDEX IF NOT EXISTS idx_team_goals_member_period ON team_performance_goals(team_member_id,period_start,period_end,active);

CREATE TABLE IF NOT EXISTS team_admin_audit (
 id VARCHAR(36) PRIMARY KEY, business_unit_id VARCHAR(36) REFERENCES business_units(id) ON DELETE SET NULL,
 actor_user_id VARCHAR(36) NOT NULL, action VARCHAR(80) NOT NULL, resource_type VARCHAR(60) NOT NULL,
 resource_id VARCHAR(36), details JSONB NOT NULL DEFAULT '{}'::jsonb, created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_team_admin_audit_unit_date ON team_admin_audit(business_unit_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_team_admin_audit_actor ON team_admin_audit(actor_user_id,created_date DESC);

INSERT INTO team_member_capacity(id,team_member_id)
SELECT md5('capacity:'||m.id),m.id FROM team_members m
WHERE NOT EXISTS(SELECT 1 FROM team_member_capacity c WHERE c.team_member_id=m.id);

CREATE OR REPLACE FUNCTION set_team_capacity_modified_date() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN NEW.updated_date=CURRENT_TIMESTAMP; RETURN NEW; END $$;
DROP TRIGGER IF EXISTS trg_team_capacity_modified ON team_member_capacity;
CREATE TRIGGER trg_team_capacity_modified BEFORE UPDATE ON team_member_capacity FOR EACH ROW EXECUTE FUNCTION set_team_capacity_modified_date();
