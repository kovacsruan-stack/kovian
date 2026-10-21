-- Onboarding preferences have no tenant_id of their own; derive ownership from the active membership.
-- Fail closed if transaction-local tenant context is absent or malformed.
ALTER TABLE public.tenant_membership_onboarding_preferences ENABLE ROW LEVEL SECURITY;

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
               AND m.tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
        )
    )
    WITH CHECK (
        EXISTS (
            SELECT 1
              FROM public.tenant_memberships m
             WHERE m.id = tenant_membership_onboarding_preferences.membership_id
               AND m.tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
        )
    );
