-- Tenant-isolated local drafts for the native MFIT workout workflow.
-- Provider tokens and external mutations are intentionally not stored by this first phase.
CREATE TABLE IF NOT EXISTS public.mfit_workout_drafts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE RESTRICT,
    actor_membership_id UUID NOT NULL,
    client_name VARCHAR(180) NOT NULL,
    state VARCHAR(32) NOT NULL DEFAULT 'DRAFT'
        CHECK (state IN ('DRAFT', 'VALIDATED', 'NEEDS_CLARIFICATION', 'CANCELLED')),
    plan JSONB NOT NULL,
    plan_sha256 CHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (tenant_id, actor_membership_id)
        REFERENCES public.tenant_memberships(tenant_id, id) ON DELETE RESTRICT,
    UNIQUE (tenant_id, id)
);

CREATE INDEX IF NOT EXISTS idx_mfit_workout_drafts_tenant_updated
    ON public.mfit_workout_drafts(tenant_id, updated_at DESC);

ALTER TABLE public.mfit_workout_drafts ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS kovian_mfit_workout_drafts_tenant_isolation
    ON public.mfit_workout_drafts;
CREATE POLICY kovian_mfit_workout_drafts_tenant_isolation
    ON public.mfit_workout_drafts
    FOR ALL
    USING (
        tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    )
    WITH CHECK (
        tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    );
