CREATE TABLE IF NOT EXISTS commercial_services (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL,
    name VARCHAR(160) NOT NULL,
    slug VARCHAR(180) NOT NULL,
    description TEXT,
    modality VARCHAR(30) NOT NULL DEFAULT 'ONLINE',
    location VARCHAR(180),
    price NUMERIC(12,2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'BRL',
    billing_period VARCHAR(30) NOT NULL DEFAULT 'MONTHLY',
    capacity INTEGER,
    availability_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_commercial_service_trainer_slug UNIQUE (trainer_id, slug),
    CONSTRAINT ck_commercial_service_modality CHECK (modality IN ('ONLINE','IN_PERSON','HYBRID')),
    CONSTRAINT ck_commercial_service_price CHECK (price >= 0)
);
CREATE INDEX IF NOT EXISTS idx_commercial_services_public ON commercial_services(active, modality, created_date DESC);
CREATE INDEX IF NOT EXISTS idx_commercial_services_trainer ON commercial_services(trainer_id, active);

CREATE TABLE IF NOT EXISTS commercial_lead_events (
    id VARCHAR(36) PRIMARY KEY,
    lead_id VARCHAR(36) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    source VARCHAR(80),
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_commercial_lead_events_lead ON commercial_lead_events(lead_id, created_date DESC);

CREATE TABLE IF NOT EXISTS commercial_coupons (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL,
    code VARCHAR(60) NOT NULL,
    discount_type VARCHAR(20) NOT NULL,
    discount_value NUMERIC(12,2) NOT NULL,
    max_uses INTEGER,
    used_count INTEGER NOT NULL DEFAULT 0,
    valid_from TIMESTAMP,
    valid_until TIMESTAMP,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_commercial_coupon_trainer_code UNIQUE (trainer_id, code),
    CONSTRAINT ck_commercial_coupon_discount CHECK (discount_value >= 0 AND discount_type IN ('PERCENT','FIXED'))
);
CREATE INDEX IF NOT EXISTS idx_commercial_coupons_active ON commercial_coupons(trainer_id, active, code);

CREATE TABLE IF NOT EXISTS commercial_referrals (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL,
    code VARCHAR(40) NOT NULL UNIQUE,
    referrer_name VARCHAR(160),
    referrer_contact VARCHAR(180),
    reward_type VARCHAR(20),
    reward_value NUMERIC(12,2),
    uses INTEGER NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS commercial_checkout_intents (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL,
    service_id VARCHAR(36) REFERENCES commercial_services(id),
    lead_id VARCHAR(36),
    coupon_id VARCHAR(36),
    referral_id VARCHAR(36),
    customer_name VARCHAR(160) NOT NULL,
    customer_email VARCHAR(320) NOT NULL,
    customer_phone VARCHAR(40),
    original_amount NUMERIC(12,2) NOT NULL,
    discount_amount NUMERIC(12,2) NOT NULL DEFAULT 0,
    final_amount NUMERIC(12,2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'BRL',
    status VARCHAR(30) NOT NULL DEFAULT 'CREATED',
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP,
    CONSTRAINT ck_commercial_checkout_amounts CHECK (original_amount >= 0 AND discount_amount >= 0 AND final_amount >= 0)
);
CREATE INDEX IF NOT EXISTS idx_commercial_checkout_trainer_date ON commercial_checkout_intents(trainer_id, created_date DESC);

CREATE TABLE IF NOT EXISTS commercial_acquisition_events (
    id VARCHAR(36) PRIMARY KEY,
    trainer_id VARCHAR(36) NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    source VARCHAR(80),
    lead_id VARCHAR(36),
    checkout_intent_id VARCHAR(36),
    value NUMERIC(12,2),
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_commercial_acquisition_trainer_date ON commercial_acquisition_events(trainer_id, created_date DESC);
