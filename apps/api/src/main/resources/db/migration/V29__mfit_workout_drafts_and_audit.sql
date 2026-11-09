-- Tenant-isolated local drafts for the native MFIT workout workflow.
-- Provider preview tokens are intentionally not persisted until a supported KMS-backed
-- encryption adapter and official MFIT server authorization are available.

CREATE TABLE public.mfit_workout_drafts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE RESTRICT,
    customer_id UUID NOT NULL,
    created_by_membership_id UUID NOT NULL,
    updated_by_membership_id UUID NOT NULL,
    name VARCHAR(180) NOT NULL,
    workflow_state VARCHAR(32) NOT NULL DEFAULT 'DRAFT'
        CHECK (workflow_state IN (
            'DRAFT', 'VALIDATED', 'PREVIEWED', 'AWAITING_APPROVAL',
            'CONFIRMING', 'SUCCEEDED', 'NEEDS_CLARIFICATION',
            'PREVIEW_EXPIRED', 'REJECTED', 'FAILED',
            'RECONCILIATION_REQUIRED', 'CANCELLED'
        )),
    workout_plan JSONB NOT NULL,
    revision INTEGER NOT NULL DEFAULT 1 CHECK (revision > 0),
    content_sha256 CHAR(64),
    provider_operation_id VARCHAR(180),
    provider_preview_expires_at TIMESTAMPTZ,
    provider_confirmation_token_ciphertext BYTEA,
    authorized_by_membership_id UUID,
    authorized_at TIMESTAMPTZ,
    confirmation_idempotency_key UUID,
    last_error_code VARCHAR(80),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (
        (authorized_by_membership_id IS NULL AND authorized_at IS NULL)
        OR
        (authorized_by_membership_id IS NOT NULL AND authorized_at IS NOT NULL)
    ),
    FOREIGN KEY (tenant_id, customer_id)
        REFERENCES public.customers(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, created_by_membership_id)
        REFERENCES public.tenant_memberships(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, updated_by_membership_id)
        REFERENCES public.tenant_memberships(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, authorized_by_membership_id)
        REFERENCES public.tenant_memberships(tenant_id, id) ON DELETE RESTRICT
);

CREATE INDEX idx_mfit_workout_drafts_tenant_customer_updated
    ON public.mfit_workout_drafts(tenant_id, customer_id, updated_at DESC);
CREATE INDEX idx_mfit_workout_drafts_tenant_state_updated
    ON public.mfit_workout_drafts(tenant_id, workflow_state, updated_at DESC);

ALTER TABLE public.mfit_workout_drafts ENABLE ROW LEVEL SECURITY;
CREATE POLICY kovian_tenant_isolation
    ON public.mfit_workout_drafts
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

CREATE TABLE public.mfit_workout_audit_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE RESTRICT,
    draft_id UUID NOT NULL,
    actor_membership_id UUID NOT NULL,
    action VARCHAR(48) NOT NULL,
    revision INTEGER NOT NULL CHECK (revision > 0),
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (tenant_id, draft_id)
        REFERENCES public.mfit_workout_drafts(tenant_id, id) ON DELETE RESTRICT,
    FOREIGN KEY (tenant_id, actor_membership_id)
        REFERENCES public.tenant_memberships(tenant_id, id) ON DELETE RESTRICT
);

CREATE INDEX idx_mfit_workout_audit_tenant_draft_time
    ON public.mfit_workout_audit_events(tenant_id, draft_id, occurred_at DESC);

ALTER TABLE public.mfit_workout_audit_events ENABLE ROW LEVEL SECURITY;
CREATE POLICY kovian_tenant_isolation
    ON public.mfit_workout_audit_events
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);
