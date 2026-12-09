-- Native Treinador Ruan IA domain, governed MFIT operation ledger, and Hybrid AI Router ledger.

CREATE TABLE trainer_student_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL,
    training_goal VARCHAR(120) NOT NULL CHECK (char_length(btrim(training_goal)) > 0),
    experience_level VARCHAR(40) NOT NULL CHECK (experience_level IN ('BEGINNER', 'INTERMEDIATE', 'ADVANCED', 'ATHLETE')),
    weekly_frequency SMALLINT NOT NULL CHECK (weekly_frequency BETWEEN 1 AND 14),
    session_duration_minutes SMALLINT NOT NULL DEFAULT 60 CHECK (session_duration_minutes BETWEEN 15 AND 240),
    injuries_and_restrictions VARCHAR(1000),
    equipment_access VARCHAR(300) NOT NULL DEFAULT 'ACADEMIA_COMPLETA',
    active_mesocycle VARCHAR(120),
    mfit_external_student_id VARCHAR(120),
    coach_notes VARCHAR(2000),
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'PAUSED', 'ARCHIVED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, id),
    UNIQUE (tenant_id, customer_id),
    FOREIGN KEY (tenant_id, customer_id) REFERENCES customers(tenant_id, id) ON DELETE CASCADE
);

CREATE INDEX idx_trainer_student_profiles_tenant_status
    ON trainer_student_profiles(tenant_id, status, updated_at DESC);

CREATE TABLE trainer_workout_plans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL,
    title VARCHAR(160) NOT NULL CHECK (char_length(btrim(title)) > 0),
    split_code VARCHAR(40) NOT NULL CHECK (char_length(btrim(split_code)) > 0),
    mesocycle_phase VARCHAR(80) NOT NULL DEFAULT 'HIPERTROFIA_BASE',
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED')),
    origin VARCHAR(40) NOT NULL DEFAULT 'MANUAL' CHECK (origin IN ('MANUAL', 'AI_DRAFT', 'MFIT_IMPORT')),
    human_confirmed BOOLEAN NOT NULL DEFAULT false,
    confirmed_by_membership_id UUID,
    confirmed_at TIMESTAMPTZ,
    coach_instructions VARCHAR(2000),
    exercises_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, id),
    FOREIGN KEY (tenant_id, customer_id) REFERENCES customers(tenant_id, id) ON DELETE CASCADE,
    FOREIGN KEY (tenant_id, confirmed_by_membership_id) REFERENCES tenant_memberships(tenant_id, id) ON DELETE SET NULL (confirmed_by_membership_id),
    CONSTRAINT chk_trainer_workout_active_requires_confirmation
        CHECK (status <> 'ACTIVE' OR human_confirmed = true)
);

CREATE INDEX idx_trainer_workout_plans_tenant_customer
    ON trainer_workout_plans(tenant_id, customer_id, status, updated_at DESC);

CREATE TABLE trainer_session_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL,
    workout_plan_id UUID,
    performed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    duration_minutes SMALLINT NOT NULL CHECK (duration_minutes BETWEEN 5 AND 360),
    rpe SMALLINT NOT NULL CHECK (rpe BETWEEN 1 AND 10),
    total_sets SMALLINT NOT NULL CHECK (total_sets BETWEEN 1 AND 200),
    total_volume_kg NUMERIC(10, 2) NOT NULL DEFAULT 0 CHECK (total_volume_kg >= 0),
    adherence_status VARCHAR(32) NOT NULL DEFAULT 'COMPLETED' CHECK (adherence_status IN ('COMPLETED', 'PARTIAL', 'MISSED')),
    session_notes VARCHAR(1500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (tenant_id, customer_id) REFERENCES customers(tenant_id, id) ON DELETE CASCADE,
    FOREIGN KEY (tenant_id, workout_plan_id) REFERENCES trainer_workout_plans(tenant_id, id) ON DELETE SET NULL (workout_plan_id)
);

CREATE INDEX idx_trainer_session_logs_tenant_customer
    ON trainer_session_logs(tenant_id, customer_id, performed_at DESC);

CREATE TABLE trainer_physical_assessments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL,
    assessed_at DATE NOT NULL DEFAULT CURRENT_DATE,
    weight_kg NUMERIC(5, 2) NOT NULL CHECK (weight_kg BETWEEN 20 AND 400),
    body_fat_pct NUMERIC(4, 1) CHECK (body_fat_pct IS NULL OR (body_fat_pct BETWEEN 2 AND 75)),
    muscle_mass_kg NUMERIC(5, 2) CHECK (muscle_mass_kg IS NULL OR (muscle_mass_kg BETWEEN 10 AND 200)),
    waist_cm NUMERIC(5, 1) CHECK (waist_cm IS NULL OR (waist_cm BETWEEN 30 AND 250)),
    hip_cm NUMERIC(5, 1) CHECK (hip_cm IS NULL OR (hip_cm BETWEEN 30 AND 250)),
    chest_cm NUMERIC(5, 1) CHECK (chest_cm IS NULL OR (chest_cm BETWEEN 30 AND 250)),
    postural_notes VARCHAR(1500),
    summary_notes VARCHAR(1500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (tenant_id, customer_id) REFERENCES customers(tenant_id, id) ON DELETE CASCADE
);

ALTER TABLE trainer_physical_assessments ADD CONSTRAINT uq_trainer_physical_assessments_tenant_id UNIQUE (tenant_id, id);

CREATE INDEX idx_trainer_physical_assessments_tenant_customer
    ON trainer_physical_assessments(tenant_id, customer_id, assessed_at DESC);

CREATE TABLE trainer_mfit_sync_operations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID,
    capability_key VARCHAR(120) NOT NULL,
    operation_summary VARCHAR(400) NOT NULL,
    preview_payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    idempotency_key VARCHAR(128) NOT NULL,
    status VARCHAR(32) NOT NULL CHECK (status IN ('PREVIEWED', 'APPROVED_PENDING_TRANSPORT', 'CANCELLED', 'FAILED')),
    requires_reconciliation BOOLEAN NOT NULL DEFAULT true,
    created_by_membership_id UUID,
    approved_by_membership_id UUID,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, idempotency_key),
    FOREIGN KEY (tenant_id, customer_id) REFERENCES customers(tenant_id, id) ON DELETE SET NULL (customer_id),
    FOREIGN KEY (tenant_id, created_by_membership_id) REFERENCES tenant_memberships(tenant_id, id) ON DELETE SET NULL (created_by_membership_id),
    FOREIGN KEY (tenant_id, approved_by_membership_id) REFERENCES tenant_memberships(tenant_id, id) ON DELETE SET NULL (approved_by_membership_id)
);

CREATE INDEX idx_trainer_mfit_sync_operations_tenant_status
    ON trainer_mfit_sync_operations(tenant_id, status, created_at DESC);

CREATE TABLE trainer_ai_routing_ledger (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID,
    task_type VARCHAR(64) NOT NULL CONSTRAINT chk_trainer_ai_routing_task_type CHECK (task_type IN ('WORKOUT_DRAFT', 'PROGRESSION_ANALYSIS', 'ASSESSMENT_COMPARISON', 'STUDENT_FEEDBACK', 'NUTRITION_ORGANIZATION')),
    selected_provider VARCHAR(64) NOT NULL CHECK (selected_provider IN ('ONLINE_GEMINI', 'LOCAL_RUNTIME', 'GOVERNED_DETERMINISTIC')),
    model_name VARCHAR(120) NOT NULL,
    pii_redacted BOOLEAN NOT NULL DEFAULT true,
    requires_human_confirmation BOOLEAN NOT NULL DEFAULT true,
    latency_ms INTEGER NOT NULL DEFAULT 0 CHECK (latency_ms >= 0),
    outcome VARCHAR(32) NOT NULL CHECK (outcome IN ('DRAFT_READY', 'FALLBACK_DRAFT_READY', 'RATE_LIMITED', 'FAILED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (tenant_id, customer_id) REFERENCES customers(tenant_id, id) ON DELETE SET NULL (customer_id)
);

CREATE INDEX idx_trainer_ai_routing_ledger_tenant_created
    ON trainer_ai_routing_ledger(tenant_id, created_at DESC);

DO $rls$
DECLARE
    tbl text;
BEGIN
    FOREACH tbl IN ARRAY ARRAY[
        'trainer_student_profiles',
        'trainer_workout_plans',
        'trainer_session_logs',
        'trainer_physical_assessments',
        'trainer_mfit_sync_operations',
        'trainer_ai_routing_ledger'
    ]
    LOOP
        EXECUTE format('ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY', tbl);
        EXECUTE format(
            'CREATE POLICY kovian_tenant_isolation ON public.%I FOR ALL USING (tenant_id = nullif(current_setting(''kovian.tenant_id'', true), '''')::uuid) WITH CHECK (tenant_id = nullif(current_setting(''kovian.tenant_id'', true), '''')::uuid)',
            tbl
        );
    END LOOP;
END
$rls$;
