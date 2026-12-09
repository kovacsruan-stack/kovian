-- KOVIAN 2.0 - Migration V33: Runtime Role Separation & Mandatory FORCE ROW LEVEL SECURITY
--
-- 1. Creates a dedicated unprivileged runtime role 'kovian_runtime' with NOBYPASSRLS and NOSUPERUSER.
-- 2. Grants 'kovian_runtime' to the session user so transaction-local SET LOCAL ROLE switches can occur.
-- 3. Enforces FORCE ROW LEVEL SECURITY on all public tables (excluding Flyway metadata) so that
--    row-level security policies apply unconditionally to all queries, including table owners.

DO $roles$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_runtime') THEN
        CREATE ROLE kovian_runtime NOLOGIN NOBYPASSRLS NOSUPERUSER NOCREATEDB NOCREATEROLE;
    END IF;
END
$roles$;

GRANT USAGE ON SCHEMA public TO kovian_runtime;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO kovian_runtime;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO kovian_runtime;
GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA public TO kovian_runtime;

DO $grant_role$
BEGIN
    EXECUTE format('GRANT kovian_runtime TO %I', CURRENT_USER);
EXCEPTION WHEN OTHERS THEN
    NULL;
END
$grant_role$;

ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO kovian_runtime;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT USAGE, SELECT ON SEQUENCES TO kovian_runtime;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT EXECUTE ON FUNCTIONS TO kovian_runtime;

DO $force_rls$
DECLARE
    t record;
BEGIN
    FOR t IN
        SELECT tablename
        FROM pg_tables
        WHERE schemaname = 'public'
          AND tablename <> 'flyway_schema_history'
    LOOP
        EXECUTE format('ALTER TABLE public.%I FORCE ROW LEVEL SECURITY', t.tablename);
    END LOOP;
END
$force_rls$;
