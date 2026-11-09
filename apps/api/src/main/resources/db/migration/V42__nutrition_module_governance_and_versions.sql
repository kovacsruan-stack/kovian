-- KOVIAN 2.0 - V42: governed nutrition profiles, immutable plan versions and AI analysis history.
-- Additive migration: preserves V30/V40 plan data and existing check-in records.

ALTER TABLE public.trainer_nutrition_plans
    ADD COLUMN IF NOT EXISTS version_no INTEGER NOT NULL DEFAULT 1 CHECK (version_no >= 1),
    ADD COLUMN IF NOT EXISTS origin VARCHAR(32) NOT NULL DEFAULT 'TRAINER',
    ADD COLUMN IF NOT EXISTS nutritionist_validated_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS nutritionist_validation_notes VARCHAR(2000),
    ADD COLUMN IF NOT EXISTS nutritionist_validation_reference VARCHAR(500);

-- Energy/macronutrient values are optional professional-entered data, not AI-generated defaults.
ALTER TABLE public.trainer_nutrition_plans
    ALTER COLUMN bmr_kcal DROP NOT NULL,
    ALTER COLUMN tdee_kcal DROP NOT NULL,
    ALTER COLUMN target_kcal DROP NOT NULL,
    ALTER COLUMN protein_g DROP NOT NULL,
    ALTER COLUMN carbs_g DROP NOT NULL,
    ALTER COLUMN fat_g DROP NOT NULL,
    ALTER COLUMN hydration_ml DROP NOT NULL;

CREATE TABLE IF NOT EXISTS public.trainer_nutrition_profiles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL,
    objective VARCHAR(300),
    meal_routine VARCHAR(2000),
    meal_times_json JSONB NOT NULL DEFAULT '[]'::jsonb CHECK (jsonb_typeof(meal_times_json) = 'array'),
    food_preferences_json JSONB NOT NULL DEFAULT '[]'::jsonb CHECK (jsonb_typeof(food_preferences_json) = 'array'),
    avoided_foods_json JSONB NOT NULL DEFAULT '[]'::jsonb CHECK (jsonb_typeof(avoided_foods_json) = 'array'),
    allergies_json JSONB NOT NULL DEFAULT '[]'::jsonb CHECK (jsonb_typeof(allergies_json) = 'array'),
    intolerances_json JSONB NOT NULL DEFAULT '[]'::jsonb CHECK (jsonb_typeof(intolerances_json) = 'array'),
    restrictions_json JSONB NOT NULL DEFAULT '[]'::jsonb CHECK (jsonb_typeof(restrictions_json) = 'array'),
    reported_supplements_json JSONB NOT NULL DEFAULT '[]'::jsonb CHECK (jsonb_typeof(reported_supplements_json) = 'array'),
    notes VARCHAR(2000),
    consent_recorded_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_trainer_nutrition_profile_customer FOREIGN KEY (tenant_id, customer_id)
        REFERENCES public.customers(tenant_id, id) ON DELETE CASCADE,
    CONSTRAINT uq_trainer_nutrition_profile_customer UNIQUE (tenant_id, customer_id)
);

CREATE TABLE IF NOT EXISTS public.trainer_nutrition_plan_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    nutrition_plan_id UUID NOT NULL,
    version_number INTEGER NOT NULL CHECK (version_number >= 1),
    status VARCHAR(32) NOT NULL CHECK (status IN ('DRAFT', 'PENDING_REVIEW', 'APPROVED', 'REJECTED', 'SUPERSEDED', 'CANCELLED')),
    origin VARCHAR(32) NOT NULL CHECK (origin IN ('AI_DRAFT', 'TRAINER_EDITED', 'EXTERNAL_VALIDATION')),
    snapshot_json JSONB NOT NULL CHECK (jsonb_typeof(snapshot_json) = 'object'),
    nutritionist_name VARCHAR(160),
    nutritionist_crn VARCHAR(40),
    validated_at TIMESTAMPTZ,
    validation_notes VARCHAR(2000),
    validation_reference VARCHAR(500),
    registered_by_membership_id UUID REFERENCES public.tenant_memberships(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_trainer_nutrition_version_plan FOREIGN KEY (tenant_id, nutrition_plan_id)
        REFERENCES public.trainer_nutrition_plans(tenant_id, id) ON DELETE CASCADE,
    CONSTRAINT uq_trainer_nutrition_plan_version UNIQUE (tenant_id, nutrition_plan_id, version_number),
    CONSTRAINT chk_trainer_nutrition_version_approval CHECK (
        status <> 'APPROVED' OR (
            nutritionist_name IS NOT NULL AND char_length(btrim(nutritionist_name)) >= 3
            AND nutritionist_crn IS NOT NULL AND validated_at IS NOT NULL
        )
    )
);

CREATE TABLE IF NOT EXISTS public.trainer_nutrition_analyses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL,
    analysis_json JSONB NOT NULL CHECK (jsonb_typeof(analysis_json) = 'object'),
    model_provider VARCHAR(80),
    prompt_version VARCHAR(40) NOT NULL,
    data_period_start DATE,
    data_period_end DATE,
    data_sufficiency VARCHAR(24) NOT NULL DEFAULT 'UNKNOWN'
        CHECK (data_sufficiency IN ('INSUFFICIENT', 'LIMITED', 'SUFFICIENT', 'UNKNOWN')),
    generated_by_membership_id UUID REFERENCES public.tenant_memberships(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT fk_trainer_nutrition_analysis_customer FOREIGN KEY (tenant_id, customer_id)
        REFERENCES public.customers(tenant_id, id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_trainer_nutrition_profile_customer
    ON public.trainer_nutrition_profiles(tenant_id, customer_id);
CREATE INDEX IF NOT EXISTS idx_trainer_nutrition_versions_plan
    ON public.trainer_nutrition_plan_versions(tenant_id, nutrition_plan_id, version_number DESC);
CREATE INDEX IF NOT EXISTS idx_trainer_nutrition_analyses_customer
    ON public.trainer_nutrition_analyses(tenant_id, customer_id, created_at DESC);

-- Preserve a version snapshot for every plan that existed before V42.
INSERT INTO public.trainer_nutrition_plan_versions (
    tenant_id, nutrition_plan_id, version_number, status, origin, snapshot_json,
    nutritionist_name, nutritionist_crn, validated_at, registered_by_membership_id, created_at
)
SELECT
    p.tenant_id,
    p.id,
    p.version_no,
    CASE
        WHEN p.status = 'APPROVED' AND p.nutritionist_approved THEN 'APPROVED'
        WHEN p.status = 'ARCHIVED' THEN 'SUPERSEDED'
        WHEN p.status = 'PENDING_NUTRITIONIST_APPROVAL' THEN 'PENDING_REVIEW'
        ELSE 'DRAFT'
    END,
    CASE WHEN p.status = 'APPROVED' THEN 'EXTERNAL_VALIDATION' ELSE 'TRAINER_EDITED' END,
    jsonb_build_object(
        'title', p.title, 'objective', p.objective, 'mealPlan', p.meal_plan_json,
        'dietaryRestrictions', p.dietary_restrictions,
        'bmrKcal', p.bmr_kcal, 'tdeeKcal', p.tdee_kcal, 'targetKcal', p.target_kcal,
        'proteinG', p.protein_g, 'carbsG', p.carbs_g, 'fatG', p.fat_g,
        'hydrationMl', p.hydration_ml
    ),
    p.nutritionist_name,
    p.nutritionist_crn,
    COALESCE(p.approved_at, p.updated_at),
    p.approved_by_membership_id,
    p.updated_at
FROM public.trainer_nutrition_plans p
WHERE NOT EXISTS (
    SELECT 1 FROM public.trainer_nutrition_plan_versions v
    WHERE v.tenant_id = p.tenant_id AND v.nutrition_plan_id = p.id AND v.version_number = p.version_no
);

DO $rls$
DECLARE tbl text;
BEGIN
    FOREACH tbl IN ARRAY ARRAY[
        'trainer_nutrition_profiles',
        'trainer_nutrition_plan_versions',
        'trainer_nutrition_analyses'
    ] LOOP
        EXECUTE format('ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY', tbl);
        EXECUTE format('ALTER TABLE public.%I FORCE ROW LEVEL SECURITY', tbl);
        EXECUTE format('DROP POLICY IF EXISTS %I ON public.%I', 'tenant_isolation_' || tbl, tbl);
        EXECUTE format(
            'CREATE POLICY %I ON public.%I FOR ALL USING (tenant_id = NULLIF(current_setting(''kovian.tenant_id'', true), '''')::uuid) WITH CHECK (tenant_id = NULLIF(current_setting(''kovian.tenant_id'', true), '''')::uuid)',
            'tenant_isolation_' || tbl, tbl
        );
    END LOOP;
END
$rls$;

-- Version snapshots are append-only. Block UPDATE and direct DELETE even if a
-- parent role inherits broader table grants; allow FK cascades for tenant/customer erasure.
CREATE OR REPLACE FUNCTION public.reject_trainer_nutrition_plan_version_mutation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    IF TG_OP = 'UPDATE' THEN
        RAISE EXCEPTION 'Nutrition plan versions are immutable; create a new version instead.';
    END IF;

    IF TG_OP = 'DELETE' AND pg_trigger_depth() <= 1 THEN
        RAISE EXCEPTION 'Nutrition plan versions cannot be deleted directly; use the parent retention workflow.';
    END IF;

    RETURN OLD;
END;
$$;

DROP TRIGGER IF EXISTS trg_trainer_nutrition_plan_versions_immutable
    ON public.trainer_nutrition_plan_versions;
CREATE TRIGGER trg_trainer_nutrition_plan_versions_immutable
    BEFORE UPDATE OR DELETE ON public.trainer_nutrition_plan_versions
    FOR EACH ROW EXECUTE FUNCTION public.reject_trainer_nutrition_plan_version_mutation();

DO $grants$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_app') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.trainer_nutrition_profiles TO kovian_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.trainer_nutrition_analyses TO kovian_app;
        REVOKE UPDATE, DELETE ON public.trainer_nutrition_plan_versions FROM kovian_app;
        GRANT SELECT, INSERT ON public.trainer_nutrition_plan_versions TO kovian_app;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_runtime') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.trainer_nutrition_profiles TO kovian_runtime;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.trainer_nutrition_analyses TO kovian_runtime;
        REVOKE UPDATE, DELETE ON public.trainer_nutrition_plan_versions FROM kovian_runtime;
        GRANT SELECT, INSERT ON public.trainer_nutrition_plan_versions TO kovian_runtime;
    END IF;
END
$grants$;

-- Reduce explicit table grants. The login/runtime membership is made non-inheriting below;
-- the trigger remains the final guard against mutations performed under the runtime role.
REVOKE ALL PRIVILEGES ON TABLE public.trainer_nutrition_plan_versions
    FROM PUBLIC, kovian_app, kovian_runtime;
GRANT SELECT, INSERT ON TABLE public.trainer_nutrition_plan_versions
    TO kovian_app, kovian_runtime;

-- The login role must not inherit the runtime role's broader grants implicitly.
-- TenantTransactionExecutor explicitly performs SET LOCAL ROLE kovian_runtime
-- inside each tenant transaction; membership remains available for that switch.
ALTER ROLE kovian_app NOINHERIT;
GRANT kovian_runtime TO kovian_app WITH INHERIT FALSE;
