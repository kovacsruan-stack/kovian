-- V36__kovian_update_center.sql
-- KOVIAN 2.0 Update Center: Release Manager, Channels, Manifests, Policies, Installations e Observabilidade
-- Conforme especificação do Prompt 34: canais (DEV, BETA, STABLE), distribuição híbrida,
-- download automático com aprovação administrativa, integridade criptográfica e recuperação.

-- 1. Canais de Distribuição
CREATE TABLE IF NOT EXISTS public.software_release_channels (
    name character varying(32) PRIMARY KEY,
    description text,
    is_active boolean NOT NULL DEFAULT true,
    created_at timestamp with time zone NOT NULL DEFAULT now()
);

INSERT INTO public.software_release_channels (name, description, is_active)
VALUES 
    ('DEV', 'Canal interno de desenvolvimento e testes de ponta', true),
    ('BETA', 'Canal oficial para Studio RK - versões candidatas a lançamento homologadas', true),
    ('STABLE', 'Canal de produção final consolidado', true)
ON CONFLICT (name) DO NOTHING;

-- 2. Catálogo de Releases
CREATE TABLE IF NOT EXISTS public.software_releases (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    version character varying(64) NOT NULL UNIQUE,
    channel character varying(32) NOT NULL REFERENCES public.software_release_channels(name),
    status character varying(32) NOT NULL DEFAULT 'DRAFT',
    mandatory boolean NOT NULL DEFAULT false,
    target_schema_version integer NOT NULL,
    min_schema_version integer NOT NULL,
    min_client_version character varying(64) NOT NULL DEFAULT '1.0.0',
    max_client_version character varying(64),
    release_notes text,
    changelog_json jsonb NOT NULL DEFAULT '{}'::jsonb,
    published_at timestamp with time zone,
    created_at timestamp with time zone NOT NULL DEFAULT now(),
    updated_at timestamp with time zone NOT NULL DEFAULT now(),
    CONSTRAINT ck_software_releases_status CHECK (
        status::text = ANY (ARRAY[
            'DRAFT'::character varying,
            'BUILDING'::character varying,
            'TESTING'::character varying,
            'READY_FOR_REVIEW'::character varying,
            'APPROVED'::character varying,
            'PUBLISHED'::character varying,
            'SUSPENDED'::character varying,
            'WITHDRAWN'::character varying,
            'ARCHIVED'::character varying
        ]::text[])
    )
);

CREATE INDEX IF NOT EXISTS idx_software_releases_channel_status
    ON public.software_releases (channel, status, published_at DESC);

-- 3. Componentes da Release (Desktop, Backend JAR, Frontend)
CREATE TABLE IF NOT EXISTS public.software_release_components (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    release_id uuid NOT NULL REFERENCES public.software_releases(id) ON DELETE CASCADE,
    name character varying(64) NOT NULL,
    version character varying(64) NOT NULL,
    artifact_uri text NOT NULL,
    sha256 character varying(64) NOT NULL,
    size_bytes bigint NOT NULL,
    signature text,
    content_type character varying(128) NOT NULL DEFAULT 'application/octet-stream',
    created_at timestamp with time zone NOT NULL DEFAULT now(),
    CONSTRAINT uq_software_release_components UNIQUE (release_id, name)
);

CREATE INDEX IF NOT EXISTS idx_software_release_components_rel
    ON public.software_release_components (release_id);

-- 4. Manifestos Autenticados da Release
CREATE TABLE IF NOT EXISTS public.software_release_manifests (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    release_id uuid NOT NULL REFERENCES public.software_releases(id) ON DELETE CASCADE,
    platform character varying(64) NOT NULL DEFAULT 'windows-x64',
    manifest_json jsonb NOT NULL,
    manifest_sha256 character varying(64) NOT NULL,
    manifest_signature text NOT NULL,
    signed_by character varying(128),
    valid_until timestamp with time zone,
    created_at timestamp with time zone NOT NULL DEFAULT now(),
    CONSTRAINT uq_software_release_manifests UNIQUE (release_id, platform)
);

-- 5. Políticas de Atualização do Tenant / Workspace
CREATE TABLE IF NOT EXISTS public.software_update_policies (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid REFERENCES public.tenants(id) ON DELETE CASCADE,
    channel character varying(32) NOT NULL DEFAULT 'BETA' REFERENCES public.software_release_channels(name),
    auto_download boolean NOT NULL DEFAULT true,
    require_admin_approval boolean NOT NULL DEFAULT true,
    check_interval_seconds integer NOT NULL DEFAULT 21600,
    auto_recovery_enabled boolean NOT NULL DEFAULT true,
    max_postpone_days integer NOT NULL DEFAULT 14,
    created_at timestamp with time zone NOT NULL DEFAULT now(),
    updated_at timestamp with time zone NOT NULL DEFAULT now(),
    CONSTRAINT uq_software_update_policies_tenant UNIQUE (tenant_id)
);

-- 6. Instalações e Ciclo de Vida de Atualização
CREATE TABLE IF NOT EXISTS public.software_update_installations (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id uuid REFERENCES public.tenants(id) ON DELETE CASCADE,
    client_id character varying(128) NOT NULL,
    previous_version character varying(64) NOT NULL,
    target_version character varying(64) NOT NULL,
    channel character varying(32) NOT NULL DEFAULT 'BETA',
    lifecycle_state character varying(64) NOT NULL DEFAULT 'IDLE',
    scheduled_at timestamp with time zone NOT NULL DEFAULT now(),
    downloaded_at timestamp with time zone,
    approved_at timestamp with time zone,
    approved_by character varying(128),
    install_started_at timestamp with time zone,
    completed_at timestamp with time zone,
    error_message text,
    rollback_reason text,
    metadata jsonb NOT NULL DEFAULT '{}'::jsonb,
    created_at timestamp with time zone NOT NULL DEFAULT now(),
    updated_at timestamp with time zone NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_software_update_installations_tenant_state
    ON public.software_update_installations (tenant_id, lifecycle_state, created_at DESC);

-- 7. Eventos de Observabilidade e Auditoria do Update Center
CREATE TABLE IF NOT EXISTS public.software_update_events (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    installation_id uuid REFERENCES public.software_update_installations(id) ON DELETE CASCADE,
    tenant_id uuid REFERENCES public.tenants(id) ON DELETE CASCADE,
    event_type character varying(64) NOT NULL,
    correlation_id character varying(128),
    payload jsonb NOT NULL DEFAULT '{}'::jsonb,
    created_at timestamp with time zone NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_software_update_events_inst
    ON public.software_update_events (installation_id, created_at ASC);

-- 8. Hardening RLS (Row Level Security) e Proteção
ALTER TABLE public.software_release_channels ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.software_release_channels FORCE ROW LEVEL SECURITY;

ALTER TABLE public.software_releases ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.software_releases FORCE ROW LEVEL SECURITY;

ALTER TABLE public.software_release_components ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.software_release_components FORCE ROW LEVEL SECURITY;

ALTER TABLE public.software_release_manifests ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.software_release_manifests FORCE ROW LEVEL SECURITY;

ALTER TABLE public.software_update_policies ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.software_update_policies FORCE ROW LEVEL SECURITY;

ALTER TABLE public.software_update_installations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.software_update_installations FORCE ROW LEVEL SECURITY;

ALTER TABLE public.software_update_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.software_update_events FORCE ROW LEVEL SECURITY;

-- Políticas de Leitura para Catálogo de Releases (Platform Read)
DROP POLICY IF EXISTS kovian_channels_read_policy ON public.software_release_channels;
CREATE POLICY kovian_channels_read_policy ON public.software_release_channels
    FOR SELECT TO public USING (is_active = true);

DROP POLICY IF EXISTS kovian_releases_read_policy ON public.software_releases;
CREATE POLICY kovian_releases_read_policy ON public.software_releases
    FOR SELECT TO public USING (status IN ('PUBLISHED', 'APPROVED', 'SUSPENDED'));

DROP POLICY IF EXISTS kovian_components_read_policy ON public.software_release_components;
CREATE POLICY kovian_components_read_policy ON public.software_release_components
    FOR SELECT TO public USING (true);

DROP POLICY IF EXISTS kovian_manifests_read_policy ON public.software_release_manifests;
CREATE POLICY kovian_manifests_read_policy ON public.software_release_manifests
    FOR SELECT TO public USING (true);

-- Políticas com Isolamento Tenant para Políticas e Histórico
DROP POLICY IF EXISTS kovian_update_policies_tenant ON public.software_update_policies;
CREATE POLICY kovian_update_policies_tenant ON public.software_update_policies
    FOR ALL TO public
    USING (
        tenant_id IS NULL OR 
        tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    )
    WITH CHECK (
        tenant_id IS NULL OR 
        tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    );

DROP POLICY IF EXISTS kovian_update_installations_tenant ON public.software_update_installations;
CREATE POLICY kovian_update_installations_tenant ON public.software_update_installations
    FOR ALL TO public
    USING (
        tenant_id IS NULL OR 
        tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    )
    WITH CHECK (
        tenant_id IS NULL OR 
        tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    );

DROP POLICY IF EXISTS kovian_update_events_tenant ON public.software_update_events;
CREATE POLICY kovian_update_events_tenant ON public.software_update_events
    FOR ALL TO public
    USING (
        tenant_id IS NULL OR 
        tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    )
    WITH CHECK (
        tenant_id IS NULL OR 
        tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid
    );

-- 9. Concessão de Privilégios para Roles de Runtime
DO $grants$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_runtime') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.software_release_channels TO kovian_runtime;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.software_releases TO kovian_runtime;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.software_release_components TO kovian_runtime;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.software_release_manifests TO kovian_runtime;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.software_update_policies TO kovian_runtime;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.software_update_installations TO kovian_runtime;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.software_update_events TO kovian_runtime;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_app') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.software_release_channels TO kovian_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.software_releases TO kovian_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.software_release_components TO kovian_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.software_release_manifests TO kovian_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.software_update_policies TO kovian_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.software_update_installations TO kovian_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.software_update_events TO kovian_app;
    END IF;
END
$grants$;
