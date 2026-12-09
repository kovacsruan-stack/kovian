ALTER TABLE memberships
    ADD COLUMN IF NOT EXISTS plan_id VARCHAR(36);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_membership_plan'
    ) THEN
        ALTER TABLE memberships
            ADD CONSTRAINT fk_membership_plan
            FOREIGN KEY (plan_id) REFERENCES commercial_plans(id);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_membership_plan ON memberships(plan_id);
