-- V43: External calendar sync connection state, event mapping and durable outbox.
-- Additive only. Apply after verified backup and explicit operator authorization.
CREATE TABLE IF NOT EXISTS public.calendar_sync_connections (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
 tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
 provider VARCHAR(16) NOT NULL CHECK (provider IN ('GOOGLE','ICLOUD','OUTLOOK')),
 calendar_id VARCHAR(512) NOT NULL,
 account_label VARCHAR(254),
 direction VARCHAR(24) NOT NULL DEFAULT 'IMPORT_ONLY' CHECK (direction IN ('IMPORT_ONLY','EXPORT_ONLY','BIDIRECTIONAL')),
 connection_status VARCHAR(24) NOT NULL DEFAULT 'NOT_CONFIGURED' CHECK (connection_status IN ('NOT_CONFIGURED','PENDING_AUTH','CONNECTED','ERROR','REVOKED')),
 enabled BOOLEAN NOT NULL DEFAULT FALSE,
 credential_reference VARCHAR(160),
 sync_cursor TEXT,
 last_synced_at TIMESTAMPTZ,
 last_error_code VARCHAR(80),
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 CONSTRAINT uq_calendar_sync_connection UNIQUE (tenant_id,provider,calendar_id),
 CONSTRAINT uq_calendar_sync_connection_tenant_id UNIQUE (tenant_id,id),
 CONSTRAINT chk_calendar_sync_cursor_size CHECK (sync_cursor IS NULL OR char_length(sync_cursor)<=4096)
);
CREATE TABLE IF NOT EXISTS public.calendar_sync_event_links (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
 tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
 connection_id UUID NOT NULL,
 kovian_event_type VARCHAR(32) NOT NULL CHECK (kovian_event_type IN ('BOOKING','SESSION')),
 kovian_event_id UUID NOT NULL,
 external_event_id VARCHAR(512) NOT NULL,
 external_ical_uid VARCHAR(512),
 external_etag VARCHAR(512),
 content_hash CHAR(64),
 sync_direction VARCHAR(16) NOT NULL CHECK (sync_direction IN ('INBOUND','OUTBOUND')),
 last_provider_modified_at TIMESTAMPTZ,
 last_synced_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 CONSTRAINT fk_calendar_sync_link_connection FOREIGN KEY (tenant_id,connection_id)
  REFERENCES public.calendar_sync_connections(tenant_id,id) ON DELETE CASCADE,
 CONSTRAINT uq_calendar_sync_external UNIQUE (tenant_id,connection_id,external_event_id),
 CONSTRAINT uq_calendar_sync_kovian UNIQUE (tenant_id,connection_id,kovian_event_type,kovian_event_id)
);
CREATE TABLE IF NOT EXISTS public.calendar_sync_outbox (
 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
 tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
 connection_id UUID NOT NULL,
 event_type VARCHAR(32) NOT NULL CHECK (event_type IN ('BOOKING','SESSION')),
 event_id UUID NOT NULL,
 operation VARCHAR(16) NOT NULL CHECK (operation IN ('UPSERT','DELETE')),
 idempotency_key VARCHAR(160) NOT NULL,
 payload_json JSONB NOT NULL CHECK (jsonb_typeof(payload_json)='object'),
 status VARCHAR(16) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','PROCESSING','SUCCEEDED','RETRY','DEAD')),
 attempt_count INTEGER NOT NULL DEFAULT 0 CHECK (attempt_count>=0),
 next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 locked_at TIMESTAMPTZ,
 last_error_code VARCHAR(80),
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 CONSTRAINT fk_calendar_sync_outbox_connection FOREIGN KEY (tenant_id,connection_id)
  REFERENCES public.calendar_sync_connections(tenant_id,id) ON DELETE CASCADE,
 CONSTRAINT uq_calendar_sync_outbox_idempotency UNIQUE (tenant_id,idempotency_key)
);
CREATE INDEX IF NOT EXISTS idx_calendar_sync_outbox_pending ON public.calendar_sync_outbox(status,next_attempt_at,created_at) WHERE status IN ('PENDING','RETRY');
CREATE INDEX IF NOT EXISTS idx_calendar_sync_links_kovian ON public.calendar_sync_event_links(tenant_id,kovian_event_type,kovian_event_id);
CREATE INDEX IF NOT EXISTS idx_calendar_sync_connections_enabled ON public.calendar_sync_connections(tenant_id,provider) WHERE enabled=TRUE;
DO $rls$
DECLARE tbl text;
BEGIN
 FOREACH tbl IN ARRAY ARRAY['calendar_sync_connections','calendar_sync_event_links','calendar_sync_outbox'] LOOP
  EXECUTE format('ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY',tbl);
  EXECUTE format('ALTER TABLE public.%I FORCE ROW LEVEL SECURITY',tbl);
  EXECUTE format('DROP POLICY IF EXISTS %I ON public.%I','tenant_isolation_'||tbl,tbl);
  EXECUTE format('CREATE POLICY %I ON public.%I FOR ALL USING (tenant_id = NULLIF(current_setting(''kovian.tenant_id'',true),'''')::uuid) WITH CHECK (tenant_id = NULLIF(current_setting(''kovian.tenant_id'',true),'''')::uuid)','tenant_isolation_'||tbl,tbl);
 END LOOP;
END
$rls$;
DO $grants$
BEGIN
 IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname='kovian_runtime') THEN
  GRANT SELECT,INSERT,UPDATE,DELETE ON public.calendar_sync_connections TO kovian_runtime;
  GRANT SELECT,INSERT,UPDATE,DELETE ON public.calendar_sync_event_links TO kovian_runtime;
  GRANT SELECT,INSERT,UPDATE,DELETE ON public.calendar_sync_outbox TO kovian_runtime;
 END IF;
 IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname='kovian_app') THEN
  GRANT SELECT,INSERT,UPDATE,DELETE ON public.calendar_sync_connections TO kovian_app;
  GRANT SELECT,INSERT,UPDATE,DELETE ON public.calendar_sync_event_links TO kovian_app;
  GRANT SELECT,INSERT,UPDATE,DELETE ON public.calendar_sync_outbox TO kovian_app;
 END IF;
END
$grants$;
