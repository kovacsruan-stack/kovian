-- Optimize the tenant context lookup in RLS predicates.
-- Wrapping current_setting in a scalar subquery lets PostgreSQL evaluate it as an initplan
-- instead of reevaluating it for every candidate row. Keep the exact fail-closed predicate
-- and preserve the backend-only browser-role grants established by V25.
DO $migration$
DECLARE
    item record;
    policy_name text := 'kovian_tenant_isolation';
BEGIN
    FOR item IN
        SELECT tablename AS table_name
          FROM pg_policies
         WHERE schemaname = 'public'
           AND policyname = policy_name
         ORDER BY tablename
    LOOP
        EXECUTE format('DROP POLICY %I ON public.%I', policy_name, item.table_name);
        EXECUTE format(
            'CREATE POLICY %I ON public.%I FOR ALL USING (tenant_id = (SELECT NULLIF(current_setting(''kovian.tenant_id'', true), '''')::uuid)) WITH CHECK (tenant_id = (SELECT NULLIF(current_setting(''kovian.tenant_id'', true), '''')::uuid))',
            policy_name, item.table_name
        );
    END LOOP;
END
$migration$;

-- The onboarding preferences table derives tenant ownership through membership_id.
DROP POLICY IF EXISTS kovian_membership_onboarding_tenant_isolation
    ON public.tenant_membership_onboarding_preferences;

CREATE POLICY kovian_membership_onboarding_tenant_isolation
    ON public.tenant_membership_onboarding_preferences
    FOR ALL
    USING (
        EXISTS (
            SELECT 1
              FROM public.tenant_memberships m
             WHERE m.id = tenant_membership_onboarding_preferences.membership_id
               AND m.tenant_id = (SELECT NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
        )
    )
    WITH CHECK (
        EXISTS (
            SELECT 1
              FROM public.tenant_memberships m
             WHERE m.id = tenant_membership_onboarding_preferences.membership_id
               AND m.tenant_id = (SELECT NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
        )
    );
