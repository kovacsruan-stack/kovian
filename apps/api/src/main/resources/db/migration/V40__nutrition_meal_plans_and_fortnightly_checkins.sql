-- KOVIAN 2.0 - V40: meal-plan content and structured fortnightly check-ins
ALTER TABLE public.trainer_nutrition_plans
    ADD COLUMN IF NOT EXISTS meal_plan_json JSONB NOT NULL DEFAULT '[]'::jsonb;
ALTER TABLE public.trainer_nutrition_plans
    ADD CONSTRAINT trainer_nutrition_meal_plan_array
    CHECK (jsonb_typeof(meal_plan_json) = 'array');
CREATE TABLE IF NOT EXISTS public.trainer_wellness_checkins (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    customer_id UUID NOT NULL,
    checked_at DATE NOT NULL DEFAULT CURRENT_DATE,
    energy_level SMALLINT NOT NULL CHECK (energy_level BETWEEN 1 AND 5),
    sleep_quality SMALLINT NOT NULL CHECK (sleep_quality BETWEEN 1 AND 5),
    training_adherence_pct SMALLINT NOT NULL CHECK (training_adherence_pct BETWEEN 0 AND 100),
    nutrition_adherence_pct SMALLINT NOT NULL CHECK (nutrition_adherence_pct BETWEEN 0 AND 100),
    soreness_level SMALLINT NOT NULL CHECK (soreness_level BETWEEN 1 AND 5),
    pain_reported BOOLEAN NOT NULL DEFAULT FALSE,
    pain_notes VARCHAR(1200),
    general_notes VARCHAR(2000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_trainer_checkin_customer FOREIGN KEY (tenant_id, customer_id)
        REFERENCES public.customers(tenant_id, id) ON DELETE CASCADE,
    CONSTRAINT uq_trainer_checkin_customer_date UNIQUE (tenant_id, customer_id, checked_at),
    CONSTRAINT uq_trainer_checkin_tenant_id UNIQUE (tenant_id, id)
);
CREATE INDEX IF NOT EXISTS idx_trainer_checkins_customer_date
    ON public.trainer_wellness_checkins(tenant_id, customer_id, checked_at DESC);
ALTER TABLE public.trainer_wellness_checkins ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.trainer_wellness_checkins FORCE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS tenant_isolation_trainer_wellness_checkins ON public.trainer_wellness_checkins;
CREATE POLICY tenant_isolation_trainer_wellness_checkins ON public.trainer_wellness_checkins
    FOR ALL USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);
DO $grants$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_app') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.trainer_wellness_checkins TO kovian_app;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_runtime') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.trainer_wellness_checkins TO kovian_runtime;
    END IF;
END
$grants$;
