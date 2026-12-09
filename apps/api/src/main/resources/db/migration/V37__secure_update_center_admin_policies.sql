-- KOVIAN 2.0 - V37: least-privilege Update Center administration and tenant isolation.
-- No existing data is modified or deleted by this migration.

DO $roles$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_release_manager') THEN
        CREATE ROLE kovian_release_manager NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    ELSE
        ALTER ROLE kovian_release_manager NOLOGIN NOSUPERUSER NOBYPASSRLS NOCREATEDB NOCREATEROLE;
    END IF;
END
$roles$;

GRANT kovian_release_manager TO kovian_app;
GRANT USAGE ON SCHEMA public TO kovian_release_manager;

GRANT SELECT, INSERT, UPDATE, DELETE
    ON public.software_release_channels,
       public.software_releases,
       public.software_release_components,
       public.software_release_manifests,
       public.software_update_policies,
       public.software_update_installations,
       public.software_update_events
    TO kovian_release_manager;


-- Catalog reads remain public only for active channels and published releases.
-- Mutations are reserved for the transaction-local release manager role.
DROP POLICY IF EXISTS kovian_channels_read_policy ON public.software_release_channels;
CREATE POLICY kovian_channels_read_policy
    ON public.software_release_channels
    FOR SELECT TO public
    USING (is_active = true);
CREATE POLICY kovian_channels_manager_all
    ON public.software_release_channels
    FOR ALL TO kovian_release_manager
    USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS kovian_releases_read_policy ON public.software_releases;
CREATE POLICY kovian_releases_read_policy
    ON public.software_releases
    FOR SELECT TO public
    USING (status IN ('PUBLISHED', 'APPROVED'));
CREATE POLICY kovian_releases_manager_all
    ON public.software_releases
    FOR ALL TO kovian_release_manager
    USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS kovian_components_read_policy ON public.software_release_components;
CREATE POLICY kovian_components_read_policy
    ON public.software_release_components
    FOR SELECT TO public
    USING (
        EXISTS (
            SELECT 1
              FROM public.software_releases r
             WHERE r.id = release_id
               AND r.status IN ('PUBLISHED', 'APPROVED')
        )
    );
CREATE POLICY kovian_components_manager_all
    ON public.software_release_components
    FOR ALL TO kovian_release_manager
    USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS kovian_manifests_read_policy ON public.software_release_manifests;
CREATE POLICY kovian_manifests_read_policy
    ON public.software_release_manifests
    FOR SELECT TO public
    USING (
        EXISTS (
            SELECT 1
              FROM public.software_releases r
             WHERE r.id = release_id
               AND r.status IN ('PUBLISHED', 'APPROVED')
        )
    );
CREATE POLICY kovian_manifests_manager_all
    ON public.software_release_manifests
    FOR ALL TO kovian_release_manager
    USING (true) WITH CHECK (true);

-- Global policy rows are readable by clients but writable only by the release manager.
DROP POLICY IF EXISTS kovian_update_policies_tenant ON public.software_update_policies;
CREATE POLICY kovian_update_policies_read
    ON public.software_update_policies
    FOR SELECT TO public
    USING (
        tenant_id IS NULL
        OR tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    );
CREATE POLICY kovian_update_policies_tenant_write
    ON public.software_update_policies
    FOR ALL TO kovian_runtime, kovian_app
    USING (
        tenant_id IS NOT NULL
        AND tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    )
    WITH CHECK (
        tenant_id IS NOT NULL
        AND tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    );
CREATE POLICY kovian_update_policies_manager_all
    ON public.software_update_policies
    FOR ALL TO kovian_release_manager
    USING (true) WITH CHECK (true);

-- Installation telemetry and events are tenant scoped. Null-tenant global rows are
-- readable for aggregate status only and cannot be created/modified by tenant runtime.
DROP POLICY IF EXISTS kovian_update_installations_tenant ON public.software_update_installations;
CREATE POLICY kovian_update_installations_read
    ON public.software_update_installations
    FOR SELECT TO public
    USING (
        tenant_id IS NULL
        OR tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    );
CREATE POLICY kovian_update_installations_tenant_write
    ON public.software_update_installations
    FOR ALL TO kovian_runtime, kovian_app
    USING (
        tenant_id IS NOT NULL
        AND tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    )
    WITH CHECK (
        tenant_id IS NOT NULL
        AND tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    );
CREATE POLICY kovian_update_installations_manager_all
    ON public.software_update_installations
    FOR ALL TO kovian_release_manager
    USING (true) WITH CHECK (true);

DROP POLICY IF EXISTS kovian_update_events_tenant ON public.software_update_events;
CREATE POLICY kovian_update_events_read
    ON public.software_update_events
    FOR SELECT TO public
    USING (
        tenant_id IS NULL
        OR tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    );
CREATE POLICY kovian_update_events_tenant_write
    ON public.software_update_events
    FOR ALL TO kovian_runtime, kovian_app
    USING (
        tenant_id IS NOT NULL
        AND tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    )
    WITH CHECK (
        tenant_id IS NOT NULL
        AND tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    );
CREATE POLICY kovian_update_events_manager_all
    ON public.software_update_events
    FOR ALL TO kovian_release_manager
    USING (true) WITH CHECK (true);