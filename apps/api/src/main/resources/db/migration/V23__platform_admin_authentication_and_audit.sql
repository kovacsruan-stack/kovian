-- Platform-level administration (PLATFORM_ADMIN) is strictly isolated from tenant memberships.
-- No default administrator accounts or known passwords are ever seeded in migrations.
CREATE TABLE platform_admins (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(320) NOT NULL,
    display_name VARCHAR(180) NOT NULL,
    password_hash VARCHAR(255) NOT NULL
        CHECK (password_hash ~ '^\$2[aby]\$\d{2}\$.{53}$'),
    role VARCHAR(32) NOT NULL DEFAULT 'PLATFORM_ADMIN'
        CHECK (role IN ('PLATFORM_ADMIN')),
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'SUSPENDED', 'REVOKED')),
    last_login_at TIMESTAMPTZ,
    created_by_admin_id UUID REFERENCES platform_admins(id) ON DELETE RESTRICT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX uq_platform_admins_lower_email
    ON platform_admins(lower(email));

CREATE INDEX idx_platform_admins_status
    ON platform_admins(status, created_at DESC);

COMMENT ON TABLE platform_admins IS
    'Global KOVIAN platform administrators (PLATFORM_ADMIN). Provisioned only via verified bootstrap token or existing platform admin.';

CREATE TABLE platform_admin_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    admin_id UUID NOT NULL REFERENCES platform_admins(id) ON DELETE CASCADE,
    token_digest BYTEA NOT NULL UNIQUE CHECK (octet_length(token_digest) = 32),
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    client_ip_hash CHAR(64),
    user_agent VARCHAR(255),
    CHECK (expires_at > created_at)
);

CREATE INDEX idx_platform_admin_sessions_admin_active
    ON platform_admin_sessions(admin_id, expires_at DESC)
    WHERE revoked_at IS NULL;

CREATE INDEX idx_platform_admin_sessions_expiry
    ON platform_admin_sessions(expires_at)
    WHERE revoked_at IS NULL;

COMMENT ON TABLE platform_admin_sessions IS
    'Server-side sessions for platform administrators. Only SHA-256 digests of opaque session tokens are persisted.';

CREATE TABLE platform_admin_rate_limits (
    action VARCHAR(48) NOT NULL,
    bucket_key BYTEA NOT NULL,
    window_started_at TIMESTAMPTZ NOT NULL,
    request_count INTEGER NOT NULL DEFAULT 0 CHECK (request_count >= 0),
    PRIMARY KEY (action, bucket_key)
);

CREATE INDEX idx_platform_admin_rate_limits_window
    ON platform_admin_rate_limits(window_started_at);

COMMENT ON TABLE platform_admin_rate_limits IS
    'Durable fixed-window rate limits for platform administrator login and bootstrap endpoints.';

CREATE TABLE platform_audit_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_admin_id UUID REFERENCES platform_admins(id) ON DELETE RESTRICT,
    actor_email VARCHAR(320),
    action VARCHAR(80) NOT NULL,
    resource_type VARCHAR(80) NOT NULL,
    resource_id VARCHAR(120),
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb
        CHECK (jsonb_typeof(metadata) = 'object'),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_platform_audit_events_occurred
    ON platform_audit_events(occurred_at DESC, id DESC);

CREATE INDEX idx_platform_audit_events_action
    ON platform_audit_events(action, occurred_at DESC);

CREATE FUNCTION reject_platform_audit_event_mutation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'Platform audit events are immutable and cannot be updated or deleted.';
END;
$$;

CREATE TRIGGER trg_platform_audit_events_immutable
    BEFORE UPDATE OR DELETE ON platform_audit_events
    FOR EACH ROW EXECUTE FUNCTION reject_platform_audit_event_mutation();

COMMENT ON TABLE platform_audit_events IS
    'Append-only global audit log for KOVIAN platform administration actions. Never store raw passwords, tokens, or secrets.';

CREATE TABLE platform_settings (
    setting_key VARCHAR(80) PRIMARY KEY
        CHECK (setting_key ~ '^[a-z0-9._-]{2,80}$'),
    setting_value JSONB NOT NULL,
    description VARCHAR(500) NOT NULL DEFAULT '',
    updated_by_admin_id UUID REFERENCES platform_admins(id) ON DELETE RESTRICT,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO platform_settings (setting_key, setting_value, description)
VALUES
    ('allow_self_service_workspaces', 'true'::jsonb, 'Permite criação self-service de novos workspaces por usuários autenticados com e-mail verificado.'),
    ('maintenance_mode', 'false'::jsonb, 'Indica se a plataforma está em janela de manutenção programada.'),
    ('public_booking_global_enabled', 'true'::jsonb, 'Habilita globalmente os endpoints públicos de agendamento para tenants com página pública ativa.'),
    ('support_contact_email', '"suporte@kovian.com.br"'::jsonb, 'Canal institucional de suporte operacional exibido nos painéis da plataforma.'),
    ('authorized_platform_admin_emails', '["kovacsruan@gmail.com"]'::jsonb, 'Lista de e-mails autorizados como administradores globais da plataforma (PLATFORM_ADMIN).')
ON CONFLICT (setting_key) DO NOTHING;
