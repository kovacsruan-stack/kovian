-- KOVIAN 2.0 - Migration V34: Database Security Policies, Unprivileged Bootstrap & Dedicated Roles
--
-- 1. Creates SECURITY DEFINER functions for tenant membership resolution and workspace discovery
--    allowing unprivileged authentication/bootstrap without requiring superuser or BYPASSRLS privileges.
-- 2. Adds explicit RLS policies to all 14 tables that previously had FORCE RLS without policies.
-- 3. Grants all necessary object privileges to kovian_runtime and kovian_app roles.

-- ============================================================================
-- Section 1: SECURITY DEFINER Functions for Unprivileged Bootstrap
-- ============================================================================

CREATE OR REPLACE FUNCTION public.kovian_resolve_tenant_membership(
    p_issuer text,
    p_subject text,
    p_slug text
)
RETURNS TABLE (
    tenant_id uuid,
    tenant_slug varchar,
    membership_role varchar,
    membership_id uuid
)
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, public
AS $$
    SELECT t.id AS tenant_id,
           t.slug AS tenant_slug,
           m.role AS membership_role,
           m.id AS membership_id
      FROM users u
      JOIN tenant_memberships m ON m.user_id = u.id
      JOIN tenants t ON t.id = m.tenant_id
     WHERE u.identity_issuer = p_issuer
       AND u.external_subject = p_subject
       AND t.slug = p_slug
       AND u.status = 'ACTIVE'
       AND m.status = 'ACTIVE'
       AND t.status = 'ACTIVE'
     LIMIT 2;
$$;

CREATE OR REPLACE FUNCTION public.kovian_list_active_workspaces(
    p_issuer text,
    p_subject text
)
RETURNS TABLE (
    tenant_id uuid,
    tenant_slug varchar,
    display_name varchar,
    membership_role varchar,
    membership_id uuid
)
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, public
AS $$
    SELECT t.id AS tenant_id,
           t.slug AS tenant_slug,
           t.display_name,
           m.role AS membership_role,
           m.id AS membership_id
      FROM users u
      JOIN tenant_memberships m ON m.user_id = u.id
      JOIN tenants t ON t.id = m.tenant_id
     WHERE u.identity_issuer = p_issuer
       AND u.external_subject = p_subject
       AND u.status = 'ACTIVE'
       AND m.status = 'ACTIVE'
       AND t.status = 'ACTIVE'
     ORDER BY t.display_name, t.slug;
$$;

-- ============================================================================
-- Section 2: Explicit Policies for the 14 FORCE RLS Tables
-- ============================================================================

-- Table 1: tenants
DROP POLICY IF EXISTS kovian_tenant_isolation ON public.tenants;
CREATE POLICY kovian_tenant_isolation ON public.tenants
    FOR ALL
    USING (id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

-- Tenant discovery is handled by narrowly granted backend bootstrap functions; no global tenant listing policy.

-- Table 2: users
DROP POLICY IF EXISTS kovian_users_tenant_isolation ON public.users;
CREATE POLICY kovian_users_tenant_isolation ON public.users
    FOR ALL
    USING (
        EXISTS (
            SELECT 1 FROM public.tenant_memberships m
             WHERE m.user_id = users.id
               AND m.tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
        )
        OR (identity_issuer = NULLIF(current_setting('kovian.auth_issuer', true), '')
            AND external_subject = NULLIF(current_setting('kovian.auth_subject', true), ''))
    )
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.tenant_memberships m
             WHERE m.user_id = users.id
               AND m.tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
        )
     OR (identity_issuer = NULLIF(current_setting('kovian.auth_issuer', true), '') AND external_subject = NULLIF(current_setting('kovian.auth_subject', true), '')));

-- Table 3: saas_plans
DROP POLICY IF EXISTS kovian_saas_plans_read ON public.saas_plans;
CREATE POLICY kovian_saas_plans_read ON public.saas_plans
    FOR SELECT
    USING (true);

-- Table 4: platform_settings
DROP POLICY IF EXISTS kovian_platform_settings_read ON public.platform_settings;
CREATE POLICY kovian_platform_settings_read ON public.platform_settings
    FOR SELECT
    USING (true);

-- Table 5: customer_accounts
DROP POLICY IF EXISTS kovian_customer_accounts_isolation ON public.customer_accounts;
CREATE POLICY kovian_customer_accounts_isolation ON public.customer_accounts
    FOR ALL
    USING (
        EXISTS (
            SELECT 1 FROM public.customer_portal_identities cpi
             WHERE cpi.external_subject = customer_accounts.id::text
               AND cpi.tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
        )
        OR id = NULLIF(current_setting('kovian.customer_account_id', true), '')::uuid
    )
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.customer_portal_identities cpi
             WHERE cpi.external_subject = customer_accounts.id::text
               AND cpi.tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
        )
        OR id = NULLIF(current_setting('kovian.customer_account_id', true), '')::uuid
    );

-- Table 6: customer_portal_sessions
DROP POLICY IF EXISTS kovian_customer_portal_sessions_isolation ON public.customer_portal_sessions;
CREATE POLICY kovian_customer_portal_sessions_isolation ON public.customer_portal_sessions
    FOR ALL
    USING (
        customer_account_id = NULLIF(current_setting('kovian.customer_account_id', true), '')::uuid
    )
    WITH CHECK (
        customer_account_id = NULLIF(current_setting('kovian.customer_account_id', true), '')::uuid
    );

-- Table 7: customer_password_resets
DROP POLICY IF EXISTS kovian_customer_password_resets_isolation ON public.customer_password_resets;
CREATE POLICY kovian_customer_password_resets_isolation ON public.customer_password_resets
    FOR ALL
    USING (
        customer_account_id = NULLIF(current_setting('kovian.customer_account_id', true), '')::uuid
    )
    WITH CHECK (
        customer_account_id = NULLIF(current_setting('kovian.customer_account_id', true), '')::uuid
    );

-- Table 8: customer_portal_rate_limits
DROP POLICY IF EXISTS kovian_customer_portal_rate_limits_policy ON public.customer_portal_rate_limits;
CREATE POLICY kovian_customer_portal_rate_limits_policy ON public.customer_portal_rate_limits
    FOR ALL
    USING (true)
    WITH CHECK (true);

-- Table 9: platform_admins
DROP POLICY IF EXISTS kovian_platform_admins_policy ON public.platform_admins;
CREATE POLICY kovian_platform_admins_policy ON public.platform_admins
    FOR ALL
    USING (
        id = NULLIF(current_setting('kovian.platform_admin_id', true), '')::uuid
    )
    WITH CHECK (
        id = NULLIF(current_setting('kovian.platform_admin_id', true), '')::uuid
    );

-- Table 10: platform_admin_sessions
DROP POLICY IF EXISTS kovian_platform_admin_sessions_policy ON public.platform_admin_sessions;
CREATE POLICY kovian_platform_admin_sessions_policy ON public.platform_admin_sessions
    FOR ALL
    USING (
        admin_id = NULLIF(current_setting('kovian.platform_admin_id', true), '')::uuid
    )
    WITH CHECK (
        admin_id = NULLIF(current_setting('kovian.platform_admin_id', true), '')::uuid
    );

-- Table 11: platform_admin_rate_limits
DROP POLICY IF EXISTS kovian_platform_admin_rate_limits_policy ON public.platform_admin_rate_limits;
CREATE POLICY kovian_platform_admin_rate_limits_policy ON public.platform_admin_rate_limits
    FOR ALL
    USING (true)
    WITH CHECK (true);

-- Table 12: platform_audit_events
DROP POLICY IF EXISTS kovian_platform_audit_events_policy ON public.platform_audit_events;
CREATE POLICY kovian_platform_audit_events_policy ON public.platform_audit_events
    FOR ALL
    USING (
        actor_admin_id = NULLIF(current_setting('kovian.platform_admin_id', true), '')::uuid
    )
    WITH CHECK (
        actor_admin_id = NULLIF(current_setting('kovian.platform_admin_id', true), '')::uuid
    );

-- Table 13: stripe_webhook_events
DROP POLICY IF EXISTS kovian_stripe_webhook_events_policy ON public.stripe_webhook_events;
CREATE POLICY kovian_stripe_webhook_events_policy ON public.stripe_webhook_events
    FOR ALL
    USING (true)
    WITH CHECK (true);

-- Table 14: tenant_payment_webhook_events
DROP POLICY IF EXISTS kovian_tenant_payment_webhook_events_policy ON public.tenant_payment_webhook_events;
CREATE POLICY kovian_tenant_payment_webhook_events_policy ON public.tenant_payment_webhook_events
    FOR ALL
    USING (true)
    WITH CHECK (true);

-- ============================================================================
-- Section 3: Role Separation & Grants
-- ============================================================================

DO $roles$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_runtime') THEN
        CREATE ROLE kovian_runtime NOLOGIN NOBYPASSRLS NOSUPERUSER NOCREATEDB NOCREATEROLE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_app') THEN
        CREATE ROLE kovian_app WITH LOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
END
$roles$;

GRANT USAGE ON SCHEMA public TO kovian_runtime, kovian_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO kovian_runtime, kovian_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO kovian_runtime, kovian_app;
GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA public TO kovian_runtime, kovian_app;

-- Bootstrap functions are privileged lookups: only the trusted backend role may invoke them.
REVOKE ALL ON FUNCTION public.kovian_resolve_tenant_membership(text, text, text) FROM PUBLIC;
DO $function_acl$ BEGIN IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN REVOKE ALL ON FUNCTION public.kovian_resolve_tenant_membership(text, text, text) FROM anon; END IF; IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN REVOKE ALL ON FUNCTION public.kovian_resolve_tenant_membership(text, text, text) FROM authenticated; END IF; IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_runtime') THEN REVOKE ALL ON FUNCTION public.kovian_resolve_tenant_membership(text, text, text) FROM kovian_runtime; END IF; END $function_acl$;
GRANT EXECUTE ON FUNCTION public.kovian_resolve_tenant_membership(text, text, text) TO kovian_app;
REVOKE ALL ON FUNCTION public.kovian_list_active_workspaces(text, text) FROM PUBLIC;
DO $function_acl$ BEGIN IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN REVOKE ALL ON FUNCTION public.kovian_list_active_workspaces(text, text) FROM anon; END IF; IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN REVOKE ALL ON FUNCTION public.kovian_list_active_workspaces(text, text) FROM authenticated; END IF; IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_runtime') THEN REVOKE ALL ON FUNCTION public.kovian_list_active_workspaces(text, text) FROM kovian_runtime; END IF; END $function_acl$;
GRANT EXECUTE ON FUNCTION public.kovian_list_active_workspaces(text, text) TO kovian_app;
GRANT kovian_runtime TO kovian_app;

DO $grant_role$
BEGIN
    EXECUTE format('GRANT kovian_runtime TO %I', CURRENT_USER);
    EXECUTE format('GRANT kovian_app TO %I', CURRENT_USER);
EXCEPTION WHEN OTHERS THEN
    NULL;
END
$grant_role$;

ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO kovian_runtime, kovian_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT USAGE, SELECT ON SEQUENCES TO kovian_runtime, kovian_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT EXECUTE ON FUNCTIONS TO kovian_runtime, kovian_app;
