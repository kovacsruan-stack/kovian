-- Defense-in-depth tenant policies for tables with a canonical UUID tenant_id.
-- These policies deny access when the backend has not set kovian.tenant_id.
-- The API must set this transaction-locally only after resolving a validated identity's active membership.
-- Do not switch the runtime connection away from the owner role until child tables and identity/bootstrap paths are covered and integration tests pass.
DO $migration$
DECLARE
    item record;
    policy_name text;
BEGIN
    FOR item IN
        SELECT c.relname AS table_name
          FROM pg_class c
          JOIN pg_namespace n ON n.oid = c.relnamespace
          JOIN pg_attribute a ON a.attrelid = c.oid
          JOIN pg_type t ON t.oid = a.atttypid
         WHERE n.nspname = 'public'
           AND c.relkind IN ('r', 'p')
           AND a.attname = 'tenant_id'
           AND NOT a.attisdropped
           AND t.typname = 'uuid'
         ORDER BY c.relname
    LOOP
        policy_name := 'kovian_tenant_isolation';
        IF NOT EXISTS (
            SELECT 1 FROM pg_policies
             WHERE schemaname = 'public'
               AND tablename = item.table_name
               AND policyname = policy_name
        ) THEN
            EXECUTE format(
                'CREATE POLICY %I ON public.%I FOR ALL USING (tenant_id = nullif(current_setting(''kovian.tenant_id'', true), '''')::uuid) WITH CHECK (tenant_id = nullif(current_setting(''kovian.tenant_id'', true), '''')::uuid)',
                policy_name, item.table_name
            );
        END IF;
    END LOOP;
END
$migration$;
