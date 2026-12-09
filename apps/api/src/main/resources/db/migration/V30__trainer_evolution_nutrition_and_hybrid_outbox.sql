-- V30: KOVIAN Private Hybrid V2 — Exercise Catalog, Governed Smart Nutrition, Physical Assessment Evolution & Idempotent Hybrid Sync Outbox.

ALTER TABLE trainer_physical_assessments
    ADD COLUMN IF NOT EXISTS height_cm NUMERIC(5, 1) CHECK (height_cm IS NULL OR (height_cm BETWEEN 100 AND 250)),
    ADD COLUMN IF NOT EXISTS bmi NUMERIC(4, 1) CHECK (bmi IS NULL OR (bmi BETWEEN 10 AND 80)),
    ADD COLUMN IF NOT EXISTS protocol_method VARCHAR(80) NOT NULL DEFAULT 'POLLOCK_7_DOBRAS';

ALTER TABLE trainer_ai_routing_ledger
    DROP CONSTRAINT IF EXISTS trainer_ai_routing_ledger_task_type_check,
    DROP CONSTRAINT IF EXISTS chk_trainer_ai_routing_task_type;

ALTER TABLE trainer_ai_routing_ledger
    ADD CONSTRAINT chk_trainer_ai_routing_task_type
        CHECK (task_type IN ('WORKOUT_DRAFT', 'PROGRESSION_ANALYSIS', 'ASSESSMENT_COMPARISON', 'STUDENT_FEEDBACK', 'NUTRITION_ORGANIZATION'));

CREATE TABLE trainer_exercise_catalog (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name VARCHAR(160) NOT NULL CHECK (char_length(btrim(name)) > 0),
    primary_muscle_group VARCHAR(80) NOT NULL CHECK (char_length(btrim(primary_muscle_group)) > 0),
    secondary_muscles VARCHAR(240),
    equipment VARCHAR(80) NOT NULL DEFAULT 'LIVRE',
    movement_pattern VARCHAR(80) NOT NULL DEFAULT 'MULTIARTICULAR',
    execution_notes VARCHAR(1500),
    substitutions VARCHAR(600),
    video_reference_url VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, id),
    UNIQUE (tenant_id, name)
);

CREATE INDEX idx_trainer_exercise_catalog_tenant_muscle
    ON trainer_exercise_catalog(tenant_id, primary_muscle_group, name ASC);

CREATE TABLE trainer_nutrition_plans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL,
    title VARCHAR(160) NOT NULL CHECK (char_length(btrim(title)) > 0),
    objective VARCHAR(120) NOT NULL CHECK (char_length(btrim(objective)) > 0),
    bmr_kcal INTEGER NOT NULL CHECK (bmr_kcal BETWEEN 800 AND 6000),
    tdee_kcal INTEGER NOT NULL CHECK (tdee_kcal BETWEEN 900 AND 9000),
    target_kcal INTEGER NOT NULL CHECK (target_kcal BETWEEN 800 AND 9000),
    protein_g INTEGER NOT NULL CHECK (protein_g BETWEEN 20 AND 500),
    carbs_g INTEGER NOT NULL CHECK (carbs_g BETWEEN 0 AND 1200),
    fat_g INTEGER NOT NULL CHECK (fat_g BETWEEN 15 AND 400),
    hydration_ml INTEGER NOT NULL DEFAULT 2500 CHECK (hydration_ml BETWEEN 500 AND 10000),
    dietary_restrictions VARCHAR(600),
    estimated_weekly_cost_brl NUMERIC(10, 2) CHECK (estimated_weekly_cost_brl IS NULL OR estimated_weekly_cost_brl >= 0),
    meals_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    shopping_list_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    status VARCHAR(40) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PENDING_NUTRITIONIST_APPROVAL', 'APPROVED', 'ARCHIVED')),
    nutritionist_approved BOOLEAN NOT NULL DEFAULT false,
    nutritionist_name VARCHAR(160),
    nutritionist_crn VARCHAR(40),
    approved_by_membership_id UUID,
    approved_at TIMESTAMPTZ,
    clinical_disclaimer VARCHAR(600) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, id),
    FOREIGN KEY (tenant_id, customer_id) REFERENCES customers(tenant_id, id) ON DELETE CASCADE,
    FOREIGN KEY (tenant_id, approved_by_membership_id) REFERENCES tenant_memberships(tenant_id, id) ON DELETE SET NULL (approved_by_membership_id),
    CONSTRAINT chk_nutrition_plan_approved_requires_nutritionist
        CHECK (
            (status <> 'APPROVED' AND nutritionist_approved = false)
            OR (
                status = 'APPROVED'
                AND nutritionist_approved = true
                AND nutritionist_name IS NOT NULL
                AND char_length(btrim(nutritionist_name)) >= 3
                AND nutritionist_crn IS NOT NULL
                AND nutritionist_crn ~ '^CRN-[0-9]{1,2}[ /A-Z0-9-]{2,20}$'
            )
        )
);

CREATE INDEX idx_trainer_nutrition_plans_tenant_customer
    ON trainer_nutrition_plans(tenant_id, customer_id, status, updated_at DESC);

CREATE TABLE hybrid_client_sync_ledger (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    idempotency_key VARCHAR(128) NOT NULL,
    client_channel VARCHAR(32) NOT NULL CHECK (client_channel IN ('WINDOWS_DESKTOP', 'PRIVATE_WEB')),
    operation_type VARCHAR(80) NOT NULL CHECK (char_length(btrim(operation_type)) > 0),
    entity_type VARCHAR(80) NOT NULL CHECK (char_length(btrim(entity_type)) > 0),
    entity_id UUID,
    sequence_number BIGINT NOT NULL DEFAULT 1 CHECK (sequence_number >= 1),
    base_version INTEGER NOT NULL DEFAULT 1 CHECK (base_version >= 1),
    retry_count SMALLINT NOT NULL DEFAULT 0 CHECK (retry_count >= 0),
    status VARCHAR(32) NOT NULL CHECK (status IN ('APPLIED', 'DUPLICATE_IGNORED', 'CONFLICT_DETECTED', 'DEAD_LETTER')),
    conflict_reason VARCHAR(500),
    payload_summary JSONB NOT NULL DEFAULT '{}'::jsonb,
    applied_by_membership_id UUID,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, idempotency_key),
    FOREIGN KEY (tenant_id, applied_by_membership_id) REFERENCES tenant_memberships(tenant_id, id) ON DELETE SET NULL (applied_by_membership_id)
);

CREATE INDEX idx_hybrid_client_sync_ledger_tenant_processed
    ON hybrid_client_sync_ledger(tenant_id, processed_at DESC);

DO $rls$
DECLARE
    tbl text;
BEGIN
    FOREACH tbl IN ARRAY ARRAY[
        'trainer_exercise_catalog',
        'trainer_nutrition_plans',
        'hybrid_client_sync_ledger'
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
