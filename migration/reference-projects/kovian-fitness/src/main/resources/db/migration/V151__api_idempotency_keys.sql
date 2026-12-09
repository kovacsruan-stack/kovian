CREATE TABLE IF NOT EXISTS api_idempotency_keys (
 id UUID PRIMARY KEY,
 idempotency_key VARCHAR(200) NOT NULL,
 actor_key VARCHAR(200) NOT NULL,
 http_method VARCHAR(12) NOT NULL,
 request_path VARCHAR(500) NOT NULL,
 status VARCHAR(20) NOT NULL CHECK (status IN ('IN_PROGRESS','SUCCEEDED','FAILED')),
 response_status INTEGER,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 expires_at TIMESTAMP NOT NULL,
 UNIQUE (idempotency_key, actor_key)
);

CREATE INDEX IF NOT EXISTS idx_api_idempotency_expires ON api_idempotency_keys(expires_at);
CREATE INDEX IF NOT EXISTS idx_api_idempotency_status ON api_idempotency_keys(status, updated_date);

CREATE OR REPLACE FUNCTION update_api_idempotency_updated_date()
RETURNS TRIGGER AS $$
BEGIN
 NEW.updated_date = CURRENT_TIMESTAMP;
 RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_api_idempotency_updated ON api_idempotency_keys;
CREATE TRIGGER trg_api_idempotency_updated
BEFORE UPDATE ON api_idempotency_keys
FOR EACH ROW EXECUTE FUNCTION update_api_idempotency_updated_date();
