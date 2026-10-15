-- Per-membership tutorial preferences can follow the user across browsers without sharing state between tenant members.
CREATE TABLE tenant_membership_onboarding_preferences (
    membership_id UUID PRIMARY KEY REFERENCES tenant_memberships(id) ON DELETE CASCADE,
    checklist_dismissed BOOLEAN NOT NULL DEFAULT FALSE,
    guide_open BOOLEAN NOT NULL DEFAULT FALSE,
    guide_step SMALLINT NOT NULL DEFAULT 0 CHECK (guide_step BETWEEN 0 AND 4),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
