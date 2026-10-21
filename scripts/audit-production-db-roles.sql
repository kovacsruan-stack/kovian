-- Read-only production database security audit.
-- Run with a privileged, read-only-capable audit connection:
--   psql "$KOVIAN_AUDIT_DATABASE_URL" -v runtime_role='kovian_runtime' -f scripts/audit-production-db-roles.sql
-- This reports configuration; it does not modify grants, schemas, roles, or policies.
\set ON_ERROR_STOP on

\echo '1) Runtime role attributes (expected: all privilege flags false)'
SELECT rolname, rolsuper, rolcreatedb, rolcreaterole, rolbypassrls, rolcanlogin, rolinherit
FROM pg_catalog.pg_roles
WHERE rolname = :'runtime_role';

\echo '2) Runtime role memberships (review for privileged inherited roles)'
SELECT member.rolname AS member_role, parent.rolname AS granted_role, membership.admin_option
FROM pg_catalog.pg_auth_members membership
JOIN pg_catalog.pg_roles member ON member.oid = membership.member
JOIN pg_catalog.pg_roles parent ON parent.oid = membership.roleid
WHERE member.rolname = :'runtime_role'
ORDER BY parent.rolname;

\echo '3) Public tables owned by the runtime role (expected: zero rows)'
SELECT schemaname, tablename, tableowner
FROM pg_catalog.pg_tables
WHERE schemaname = 'public' AND tableowner = :'runtime_role'
ORDER BY tablename;

\echo '4) Public table RLS state (review every row; migration history may be intentionally excluded)'
SELECT table_ns.nspname AS schema_name, table_class.relname AS table_name,
       pg_catalog.pg_get_userbyid(table_class.relowner) AS owner,
       table_class.relrowsecurity AS row_level_security_enabled,
       table_class.relforcerowsecurity AS force_row_level_security
FROM pg_catalog.pg_class table_class
JOIN pg_catalog.pg_namespace table_ns ON table_ns.oid = table_class.relnamespace
WHERE table_ns.nspname = 'public'
  AND table_class.relkind IN ('r', 'p')
ORDER BY table_class.relname;

\echo '5) Tables with tenant_id but no enabled RLS (expected: zero rows)'
SELECT table_ns.nspname AS schema_name, table_class.relname AS table_name
FROM pg_catalog.pg_class table_class
JOIN pg_catalog.pg_namespace table_ns ON table_ns.oid = table_class.relnamespace
WHERE table_ns.nspname = 'public'
  AND table_class.relkind IN ('r', 'p')
  AND EXISTS (
    SELECT 1
    FROM pg_catalog.pg_attribute column_info
    WHERE column_info.attrelid = table_class.oid
      AND column_info.attname = 'tenant_id'
      AND column_info.attnum > 0
      AND NOT column_info.attisdropped
  )
  AND NOT table_class.relrowsecurity
ORDER BY table_class.relname;

\echo '6) Policy inventory for public tables'
SELECT schemaname, tablename, policyname, permissive, roles, cmd, qual, with_check
FROM pg_catalog.pg_policies
WHERE schemaname = 'public'
ORDER BY tablename, policyname;

\echo '7) Runtime-role directly granted table privileges (review against least-privilege policy)'
SELECT table_schema, table_name, privilege_type
FROM information_schema.role_table_grants
WHERE grantee = :'runtime_role'
  AND table_schema = 'public'
ORDER BY table_name, privilege_type;

\echo '8) Database and session identity'
SELECT current_database() AS database_name,
       current_user AS audit_session_role,
       current_setting('server_version') AS postgres_version;
