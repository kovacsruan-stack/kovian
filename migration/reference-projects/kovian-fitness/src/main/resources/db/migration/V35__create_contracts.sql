CREATE TABLE IF NOT EXISTS contracts (
    id VARCHAR(36) PRIMARY KEY,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(255) NOT NULL,
    last_modified_by VARCHAR(255),
    title VARCHAR(180) NOT NULL,
    content TEXT NOT NULL,
    version VARCHAR(40) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    client_id VARCHAR(36) NOT NULL,
    membership_id VARCHAR(36),
    accepted_at TIMESTAMP,
    accepted_by_user_id VARCHAR(36),
    CONSTRAINT fk_contract_client FOREIGN KEY (client_id) REFERENCES client_profiles(id),
    CONSTRAINT fk_contract_membership FOREIGN KEY (membership_id) REFERENCES memberships(id)
);

CREATE INDEX IF NOT EXISTS idx_contract_client_created ON contracts (client_id, created_date DESC);
CREATE INDEX IF NOT EXISTS idx_contract_active ON contracts (active);
CREATE INDEX IF NOT EXISTS idx_contract_membership ON contracts (membership_id);
