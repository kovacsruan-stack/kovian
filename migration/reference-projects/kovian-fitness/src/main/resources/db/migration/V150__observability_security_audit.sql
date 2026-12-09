CREATE TABLE IF NOT EXISTS security_audit_events (
 id VARCHAR(36) PRIMARY KEY,
 correlation_id VARCHAR(100),
 actor_user_id VARCHAR(36),
 actor_roles VARCHAR(500),
 event_type VARCHAR(80) NOT NULL,
 http_method VARCHAR(12),
 request_path VARCHAR(500),
 response_status INTEGER,
 client_ip VARCHAR(120),
 user_agent VARCHAR(500),
 success BOOLEAN NOT NULL,
 detail VARCHAR(1000),
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_security_audit_created ON security_audit_events(created_date DESC);
CREATE INDEX IF NOT EXISTS idx_security_audit_actor ON security_audit_events(actor_user_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_security_audit_event ON security_audit_events(event_type,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_security_audit_correlation ON security_audit_events(correlation_id);

CREATE TABLE IF NOT EXISTS platform_operational_audit (
 id VARCHAR(36) PRIMARY KEY,
 correlation_id VARCHAR(100),
 component VARCHAR(80) NOT NULL,
 event_type VARCHAR(80) NOT NULL,
 status VARCHAR(30) NOT NULL,
 duration_ms BIGINT,
 detail VARCHAR(2000),
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_platform_ops_created ON platform_operational_audit(created_date DESC);
CREATE INDEX IF NOT EXISTS idx_platform_ops_component ON platform_operational_audit(component,status,created_date DESC);
