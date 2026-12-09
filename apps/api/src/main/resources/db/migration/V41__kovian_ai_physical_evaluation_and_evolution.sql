-- KOVIAN 2.0 - Migration V41: Physical Evaluation, Anamnesis, Public Tokens & AI Evolution Intelligence
-- Strict multi-tenant isolation, FORCE ROW LEVEL SECURITY, and durable auditability.

-- ============================================================================
-- 1. Initial Anamnesis
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.trainer_anamnesis (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL,
    main_objective VARCHAR(300) NOT NULL,
    prior_exercise_history VARCHAR(1000),
    injuries_pain_restrictions VARCHAR(1500),
    health_conditions VARCHAR(1500),
    safety_medications VARCHAR(1000),
    additional_notes VARCHAR(2000),
    completed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_trainer_anamnesis_customer FOREIGN KEY (tenant_id, customer_id)
        REFERENCES public.customers(tenant_id, id) ON DELETE CASCADE,
    CONSTRAINT uq_trainer_anamnesis_customer UNIQUE (tenant_id, customer_id)
);

CREATE INDEX IF NOT EXISTS idx_trainer_anamnesis_customer
    ON public.trainer_anamnesis(tenant_id, customer_id);

ALTER TABLE public.trainer_anamnesis ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.trainer_anamnesis FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_trainer_anamnesis ON public.trainer_anamnesis;
CREATE POLICY tenant_isolation_trainer_anamnesis ON public.trainer_anamnesis
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

-- ============================================================================
-- 2. Enhance Physical Assessments with RK Official Circumferences & Photos
-- ============================================================================
ALTER TABLE public.trainer_physical_assessments
    ADD COLUMN IF NOT EXISTS abdomen_cm NUMERIC(5, 1) CHECK (abdomen_cm IS NULL OR (abdomen_cm BETWEEN 30 AND 250)),
    ADD COLUMN IF NOT EXISTS arm_right_cm NUMERIC(5, 1) CHECK (arm_right_cm IS NULL OR (arm_right_cm BETWEEN 15 AND 100)),
    ADD COLUMN IF NOT EXISTS arm_left_cm NUMERIC(5, 1) CHECK (arm_left_cm IS NULL OR (arm_left_cm BETWEEN 15 AND 100)),
    ADD COLUMN IF NOT EXISTS thigh_right_cm NUMERIC(5, 1) CHECK (thigh_right_cm IS NULL OR (thigh_right_cm BETWEEN 20 AND 150)),
    ADD COLUMN IF NOT EXISTS thigh_left_cm NUMERIC(5, 1) CHECK (thigh_left_cm IS NULL OR (thigh_left_cm BETWEEN 20 AND 150)),
    ADD COLUMN IF NOT EXISTS photos_consent BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS photos_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    ADD COLUMN IF NOT EXISTS assessment_type VARCHAR(32) NOT NULL DEFAULT 'FULL_45_DAYS';

-- ============================================================================
-- 3. Public Assessment Form Tokens (No Student Portal / WhatsApp Links)
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.trainer_assessment_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    form_type VARCHAR(32) NOT NULL DEFAULT 'CHECKIN',
    single_use BOOLEAN NOT NULL DEFAULT TRUE,
    used_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_trainer_token_customer FOREIGN KEY (tenant_id, customer_id)
        REFERENCES public.customers(tenant_id, id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_trainer_token_hash ON public.trainer_assessment_tokens(token_hash);
CREATE INDEX IF NOT EXISTS idx_trainer_token_customer ON public.trainer_assessment_tokens(tenant_id, customer_id);

ALTER TABLE public.trainer_assessment_tokens ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.trainer_assessment_tokens FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_trainer_assessment_tokens ON public.trainer_assessment_tokens;
CREATE POLICY tenant_isolation_trainer_assessment_tokens ON public.trainer_assessment_tokens
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

-- ============================================================================
-- 4. KOVIAN IA Recommendations (Mandatory Human Approval Flow)
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.trainer_ai_recommendations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL,
    assessment_id UUID,
    checkin_id UUID,
    current_workout_summary VARCHAR(600),
    problem_opportunity VARCHAR(600) NOT NULL,
    evidence VARCHAR(1200) NOT NULL,
    suggestion VARCHAR(1500) NOT NULL,
    rationale VARCHAR(1500) NOT NULL,
    expected_benefit VARCHAR(800) NOT NULL,
    risks_limitations VARCHAR(800) NOT NULL,
    confidence_level VARCHAR(32) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    edited_suggestion VARCHAR(1500),
    rejection_reason VARCHAR(600),
    reviewed_by_membership_id UUID,
    reviewed_at TIMESTAMPTZ,
    applied_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_trainer_ai_rec_customer FOREIGN KEY (tenant_id, customer_id)
        REFERENCES public.customers(tenant_id, id) ON DELETE CASCADE,
    CONSTRAINT fk_trainer_ai_rec_assessment FOREIGN KEY (tenant_id, assessment_id)
        REFERENCES public.trainer_physical_assessments(tenant_id, id) ON DELETE SET NULL (assessment_id),
    CONSTRAINT fk_trainer_ai_rec_checkin FOREIGN KEY (tenant_id, checkin_id)
        REFERENCES public.trainer_wellness_checkins(tenant_id, id) ON DELETE SET NULL (checkin_id),
    CONSTRAINT fk_trainer_ai_rec_reviewer FOREIGN KEY (tenant_id, reviewed_by_membership_id)
        REFERENCES public.tenant_memberships(tenant_id, id) ON DELETE SET NULL (reviewed_by_membership_id)
);

CREATE INDEX IF NOT EXISTS idx_trainer_ai_rec_customer ON public.trainer_ai_recommendations(tenant_id, customer_id);
CREATE INDEX IF NOT EXISTS idx_trainer_ai_rec_status ON public.trainer_ai_recommendations(tenant_id, status);

ALTER TABLE public.trainer_ai_recommendations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.trainer_ai_recommendations FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_trainer_ai_recommendations ON public.trainer_ai_recommendations;
CREATE POLICY tenant_isolation_trainer_ai_recommendations ON public.trainer_ai_recommendations
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

-- ============================================================================
-- 5. Intelligent Evolution Reports History
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.trainer_evolution_reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL,
    report_title VARCHAR(200) NOT NULL,
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    metrics_summary_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    ai_interpretation_text TEXT NOT NULL,
    trainer_observations TEXT,
    generated_by_membership_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_trainer_report_customer FOREIGN KEY (tenant_id, customer_id)
        REFERENCES public.customers(tenant_id, id) ON DELETE CASCADE,
    CONSTRAINT fk_trainer_report_author FOREIGN KEY (tenant_id, generated_by_membership_id)
        REFERENCES public.tenant_memberships(tenant_id, id) ON DELETE SET NULL (generated_by_membership_id)
);

CREATE INDEX IF NOT EXISTS idx_trainer_reports_customer ON public.trainer_evolution_reports(tenant_id, customer_id, created_at DESC);

ALTER TABLE public.trainer_evolution_reports ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.trainer_evolution_reports FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_trainer_evolution_reports ON public.trainer_evolution_reports;
CREATE POLICY tenant_isolation_trainer_evolution_reports ON public.trainer_evolution_reports
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

-- ============================================================================
-- 6. Defensive Role Grants
-- ============================================================================
DO $grants$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_app') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.trainer_anamnesis TO kovian_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.trainer_assessment_tokens TO kovian_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.trainer_ai_recommendations TO kovian_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.trainer_evolution_reports TO kovian_app;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_runtime') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.trainer_anamnesis TO kovian_runtime;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.trainer_assessment_tokens TO kovian_runtime;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.trainer_ai_recommendations TO kovian_runtime;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.trainer_evolution_reports TO kovian_runtime;
    END IF;
END
$grants$;
-- ============================================================================
-- 7. Identity-scoped workspace provisioning request RLS
-- ============================================================================
-- Provisioning replay lookup happens before a tenant context exists. This
-- table therefore uses the already-verified OIDC identity context, not tenant
-- context, so idempotent retries can read only their own provisioning record.
ALTER TABLE public.workspace_provisioning_requests ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.workspace_provisioning_requests FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS kovian_workspace_provisioning_identity
    ON public.workspace_provisioning_requests;
CREATE POLICY kovian_workspace_provisioning_identity
    ON public.workspace_provisioning_requests
    FOR ALL TO kovian_app, kovian_runtime
    USING (
        identity_issuer = NULLIF(current_setting('kovian.auth_issuer', true), '')
        AND external_subject = NULLIF(current_setting('kovian.auth_subject', true), '')
    )
    WITH CHECK (
        identity_issuer = NULLIF(current_setting('kovian.auth_issuer', true), '')
        AND external_subject = NULLIF(current_setting('kovian.auth_subject', true), '')
    );

DO $provisioning_grants$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_app') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE
            ON public.workspace_provisioning_requests TO kovian_app;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_runtime') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE
            ON public.workspace_provisioning_requests TO kovian_runtime;
    END IF;
END
$provisioning_grants$;
