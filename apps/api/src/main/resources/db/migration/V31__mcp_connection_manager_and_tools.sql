-- V31__mcp_connection_manager_and_tools.sql
-- Durable persistence for external MCP server connections, tools discovery, approval requests, and tenant isolation

CREATE TABLE IF NOT EXISTS mcp_connections (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name VARCHAR(180) NOT NULL,
    server_url TEXT NOT NULL,
    transport_type VARCHAR(32) NOT NULL DEFAULT 'AUTO_DETECT',
    auth_type VARCHAR(32) NOT NULL DEFAULT 'AUTO_DETECT',
    connection_status VARCHAR(64) NOT NULL DEFAULT 'UNCONFIGURED',
    auth_status VARCHAR(64) NOT NULL DEFAULT 'PENDING',
    protocol_version VARCHAR(32),
    read_only_mode BOOLEAN NOT NULL DEFAULT FALSE,
    discovered_tools_count INT NOT NULL DEFAULT 0,
    discovered_resources_count INT NOT NULL DEFAULT 0,
    last_connected_at TIMESTAMPTZ,
    last_error_message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, id)
);

CREATE INDEX IF NOT EXISTS idx_mcp_connections_tenant ON mcp_connections(tenant_id);
CREATE INDEX IF NOT EXISTS idx_mcp_connections_status ON mcp_connections(tenant_id, connection_status);

ALTER TABLE mcp_connections ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_mcp_connections ON mcp_connections;
CREATE POLICY tenant_isolation_mcp_connections ON mcp_connections
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

CREATE TABLE IF NOT EXISTS mcp_discovered_tools (
    id UUID PRIMARY KEY,
    connection_id UUID NOT NULL,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    tool_name VARCHAR(120) NOT NULL,
    description TEXT,
    risk_level VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    requires_human_approval BOOLEAN NOT NULL DEFAULT FALSE,
    input_schema_json TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_mcp_discovered_tool UNIQUE (tenant_id, connection_id, tool_name),
    FOREIGN KEY (tenant_id, connection_id) REFERENCES mcp_connections(tenant_id, id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_mcp_tools_connection ON mcp_discovered_tools(connection_id);
CREATE INDEX IF NOT EXISTS idx_mcp_tools_tenant ON mcp_discovered_tools(tenant_id);

ALTER TABLE mcp_discovered_tools ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_mcp_discovered_tools ON mcp_discovered_tools;
CREATE POLICY tenant_isolation_mcp_discovered_tools ON mcp_discovered_tools
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

-- MCP Approval Requests (True Human Approval Gate)
CREATE TABLE IF NOT EXISTS mcp_approval_requests (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    connection_id UUID NOT NULL,
    tool_name VARCHAR(120) NOT NULL,
    arguments_hash VARCHAR(64) NOT NULL,
    arguments_json TEXT NOT NULL,
    risk_level VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',
    requested_by VARCHAR(120) NOT NULL,
    approved_by VARCHAR(120),
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    expires_at TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, id),
    FOREIGN KEY (tenant_id, connection_id) REFERENCES mcp_connections(tenant_id, id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_mcp_approvals_tenant ON mcp_approval_requests(tenant_id);
CREATE INDEX IF NOT EXISTS idx_mcp_approvals_conn ON mcp_approval_requests(connection_id);
CREATE INDEX IF NOT EXISTS idx_mcp_approvals_status ON mcp_approval_requests(tenant_id, status);

ALTER TABLE mcp_approval_requests ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_mcp_approval_requests ON mcp_approval_requests;
CREATE POLICY tenant_isolation_mcp_approval_requests ON mcp_approval_requests
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

-- MCP Tool Execution Logs (Audit & Tracing)
CREATE TABLE IF NOT EXISTS mcp_tool_execution_logs (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    connection_id UUID NOT NULL,
    tool_name VARCHAR(120) NOT NULL,
    approval_request_id UUID,
    executed_by VARCHAR(120) NOT NULL,
    arguments_hash VARCHAR(64) NOT NULL,
    execution_status VARCHAR(32) NOT NULL,
    output_summary TEXT,
    error_message TEXT,
    duration_ms BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, id),
    FOREIGN KEY (tenant_id, connection_id) REFERENCES mcp_connections(tenant_id, id) ON DELETE CASCADE,
    FOREIGN KEY (tenant_id, approval_request_id) REFERENCES mcp_approval_requests(tenant_id, id) ON DELETE SET NULL (approval_request_id)
);

CREATE INDEX IF NOT EXISTS idx_mcp_logs_tenant ON mcp_tool_execution_logs(tenant_id);
CREATE INDEX IF NOT EXISTS idx_mcp_logs_conn ON mcp_tool_execution_logs(connection_id);

ALTER TABLE mcp_tool_execution_logs ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_mcp_execution_logs ON mcp_tool_execution_logs;
CREATE POLICY tenant_isolation_mcp_execution_logs ON mcp_tool_execution_logs
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);

-- MCP Permissions Policy (Deny-by-default, persisted)
CREATE TABLE IF NOT EXISTS mcp_tool_permissions (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    connection_id UUID NOT NULL,
    tool_name VARCHAR(120) NOT NULL,
    agent_id VARCHAR(64) NOT NULL DEFAULT '*',
    allowed BOOLEAN NOT NULL DEFAULT TRUE,
    read_only_override BOOLEAN NOT NULL DEFAULT FALSE,
    requires_approval BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_mcp_tool_permission UNIQUE (tenant_id, connection_id, tool_name, agent_id),
    FOREIGN KEY (tenant_id, connection_id) REFERENCES mcp_connections(tenant_id, id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_mcp_permissions_tenant ON mcp_tool_permissions(tenant_id);

ALTER TABLE mcp_tool_permissions ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_mcp_permissions ON mcp_tool_permissions;
CREATE POLICY tenant_isolation_mcp_permissions ON mcp_tool_permissions
    FOR ALL
    USING (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('kovian.tenant_id', true), '')::uuid);
