-- KOVIAN 2.0 - Migration V39: Native WhatsApp Evolution API Integration
-- Durable persistence for WhatsApp instances, conversations, messages, outbox queue, and webhook telemetry.

-- ============================================================================
-- 1. WhatsApp Instances
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.whatsapp_instances (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    instance_name VARCHAR(64) NOT NULL,
    connection_status VARCHAR(32) NOT NULL DEFAULT 'DISCONNECTED',
    qr_code TEXT,
    phone_number VARCHAR(32),
    profile_name VARCHAR(120),
    last_connected_at TIMESTAMPTZ,
    last_disconnected_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_whatsapp_instances_tenant UNIQUE (tenant_id, instance_name),
    CONSTRAINT uq_whatsapp_instances_tenant_id UNIQUE (tenant_id, id)
);

CREATE INDEX IF NOT EXISTS idx_whatsapp_instances_tenant ON public.whatsapp_instances(tenant_id);
CREATE INDEX IF NOT EXISTS idx_whatsapp_instances_status ON public.whatsapp_instances(connection_status);

ALTER TABLE public.whatsapp_instances ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.whatsapp_instances FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_whatsapp_instances ON public.whatsapp_instances;
CREATE POLICY tenant_isolation_whatsapp_instances ON public.whatsapp_instances
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

-- ============================================================================
-- 2. WhatsApp Conversations
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.whatsapp_conversations (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    instance_id UUID NOT NULL,
    customer_id UUID,
    remote_jid VARCHAR(64) NOT NULL,
    contact_name VARCHAR(160),
    contact_phone VARCHAR(32) NOT NULL,
    unread_count INT NOT NULL DEFAULT 0,
    last_message_text TEXT,
    last_message_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_whatsapp_conv_tenant_jid UNIQUE (tenant_id, remote_jid),
    CONSTRAINT uq_whatsapp_conversations_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT fk_whatsapp_conv_instance_tenant FOREIGN KEY (tenant_id, instance_id) REFERENCES public.whatsapp_instances(tenant_id, id) ON DELETE CASCADE,
    CONSTRAINT fk_whatsapp_conv_customer_tenant FOREIGN KEY (tenant_id, customer_id) REFERENCES public.customers(tenant_id, id) ON DELETE SET NULL (customer_id)
);

CREATE INDEX IF NOT EXISTS idx_whatsapp_conv_tenant_last ON public.whatsapp_conversations(tenant_id, last_message_at DESC);
CREATE INDEX IF NOT EXISTS idx_whatsapp_conv_customer ON public.whatsapp_conversations(tenant_id, customer_id);
CREATE INDEX IF NOT EXISTS idx_whatsapp_conv_phone ON public.whatsapp_conversations(tenant_id, contact_phone);

ALTER TABLE public.whatsapp_conversations ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.whatsapp_conversations FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_whatsapp_conversations ON public.whatsapp_conversations;
CREATE POLICY tenant_isolation_whatsapp_conversations ON public.whatsapp_conversations
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

-- ============================================================================
-- 3. WhatsApp Messages
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.whatsapp_messages (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    conversation_id UUID NOT NULL,
    direction VARCHAR(16) NOT NULL,
    sender_phone VARCHAR(32),
    recipient_phone VARCHAR(32) NOT NULL,
    message_text TEXT NOT NULL,
    external_message_id VARCHAR(120),
    delivery_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    idempotency_key VARCHAR(120),
    category VARCHAR(32) NOT NULL DEFAULT 'MANUAL',
    error_message TEXT,
    sent_at TIMESTAMPTZ,
    delivered_at TIMESTAMPTZ,
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_whatsapp_messages_tenant_id UNIQUE (tenant_id, id),
    CONSTRAINT fk_whatsapp_message_conversation_tenant FOREIGN KEY (tenant_id, conversation_id) REFERENCES public.whatsapp_conversations(tenant_id, id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_whatsapp_msg_tenant ON public.whatsapp_messages(tenant_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_whatsapp_msg_conv ON public.whatsapp_messages(conversation_id, created_at ASC);
CREATE INDEX IF NOT EXISTS idx_whatsapp_msg_ext_id ON public.whatsapp_messages(external_message_id);
CREATE INDEX IF NOT EXISTS idx_whatsapp_msg_idem ON public.whatsapp_messages(tenant_id, idempotency_key);

ALTER TABLE public.whatsapp_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.whatsapp_messages FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_whatsapp_messages ON public.whatsapp_messages;
CREATE POLICY tenant_isolation_whatsapp_messages ON public.whatsapp_messages
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

-- ============================================================================
-- 4. WhatsApp Outbox (Durable Queue & Retry)
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.whatsapp_outbox (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    instance_id UUID,
    message_id UUID,
    phone_number VARCHAR(32) NOT NULL,
    message_text TEXT NOT NULL,
    category VARCHAR(32) NOT NULL DEFAULT 'MANUAL',
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    retry_count INT NOT NULL DEFAULT 0,
    max_retries INT NOT NULL DEFAULT 3,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    error_message TEXT,
    idempotency_key VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_whatsapp_outbox_idem UNIQUE (tenant_id, idempotency_key),
    CONSTRAINT fk_whatsapp_outbox_instance_tenant FOREIGN KEY (tenant_id, instance_id) REFERENCES public.whatsapp_instances(tenant_id, id) ON DELETE SET NULL (instance_id),
    CONSTRAINT fk_whatsapp_outbox_message_tenant FOREIGN KEY (tenant_id, message_id) REFERENCES public.whatsapp_messages(tenant_id, id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_whatsapp_outbox_queue ON public.whatsapp_outbox(status, next_attempt_at);
CREATE INDEX IF NOT EXISTS idx_whatsapp_outbox_tenant ON public.whatsapp_outbox(tenant_id);

ALTER TABLE public.whatsapp_outbox ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.whatsapp_outbox FORCE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_whatsapp_outbox ON public.whatsapp_outbox;
CREATE POLICY tenant_isolation_whatsapp_outbox ON public.whatsapp_outbox
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

-- ============================================================================
-- 5. WhatsApp Webhook Events (Raw Telemetry & Deduplication)
-- ============================================================================
CREATE TABLE IF NOT EXISTS public.whatsapp_webhook_events (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES public.tenants(id) ON DELETE CASCADE,
    provider VARCHAR(32) NOT NULL DEFAULT 'EVOLUTION',
    event_type VARCHAR(64) NOT NULL,
    instance_name VARCHAR(64) NOT NULL,
    payload_json TEXT NOT NULL,
    processed BOOLEAN NOT NULL DEFAULT FALSE,
    processed_at TIMESTAMPTZ,
    error_message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_whatsapp_events_tenant_instance ON public.whatsapp_webhook_events(tenant_id, instance_name, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_whatsapp_events_unproc ON public.whatsapp_webhook_events(processed) WHERE processed = FALSE;

-- ============================================================================
-- Resolve exactly one tenant for a provider instance without exposing the lookup table.
CREATE OR REPLACE FUNCTION public.kovian_resolve_whatsapp_tenant(p_instance_name text)
RETURNS uuid
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = pg_catalog, public
AS $$
    SELECT CASE WHEN count(*) = 1 THEN min(tenant_id::text)::uuid ELSE NULL END
      FROM public.whatsapp_instances
     WHERE instance_name = p_instance_name;
$$;
REVOKE ALL ON FUNCTION public.kovian_resolve_whatsapp_tenant(text) FROM PUBLIC;
DO $function_acl$ BEGIN IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon') THEN REVOKE ALL ON FUNCTION public.kovian_resolve_whatsapp_tenant(text) FROM anon; END IF; IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN REVOKE ALL ON FUNCTION public.kovian_resolve_whatsapp_tenant(text) FROM authenticated; END IF; IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_runtime') THEN REVOKE ALL ON FUNCTION public.kovian_resolve_whatsapp_tenant(text) FROM kovian_runtime; END IF; END $function_acl$;
GRANT EXECUTE ON FUNCTION public.kovian_resolve_whatsapp_tenant(text) TO kovian_app;

ALTER TABLE public.whatsapp_webhook_events ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.whatsapp_webhook_events FORCE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS tenant_isolation_whatsapp_webhook_events ON public.whatsapp_webhook_events;
CREATE POLICY tenant_isolation_whatsapp_webhook_events ON public.whatsapp_webhook_events
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);
-- 6. Role Grants (Defensive for kovian_app / kovian_runtime)
-- ============================================================================
REVOKE ALL ON TABLE public.whatsapp_webhook_events FROM PUBLIC;

DO $grants$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_app') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.whatsapp_instances TO kovian_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.whatsapp_conversations TO kovian_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.whatsapp_messages TO kovian_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.whatsapp_outbox TO kovian_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.whatsapp_webhook_events TO kovian_app;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'kovian_runtime') THEN
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.whatsapp_instances TO kovian_runtime;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.whatsapp_conversations TO kovian_runtime;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.whatsapp_messages TO kovian_runtime;
        GRANT SELECT, INSERT, UPDATE, DELETE ON public.whatsapp_outbox TO kovian_runtime;
        REVOKE ALL ON public.whatsapp_webhook_events FROM kovian_runtime;
    END IF;
END
$grants$;
