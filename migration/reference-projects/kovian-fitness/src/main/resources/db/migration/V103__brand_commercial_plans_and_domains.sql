CREATE TABLE IF NOT EXISTS brand_commercial_plans (
 id VARCHAR(36) PRIMARY KEY,
 code VARCHAR(40) NOT NULL UNIQUE,
 name VARCHAR(120) NOT NULL,
 description VARCHAR(500),
 active BOOLEAN NOT NULL DEFAULT TRUE,
 can_customize_colors BOOLEAN NOT NULL DEFAULT TRUE,
 can_customize_logo BOOLEAN NOT NULL DEFAULT FALSE,
 can_customize_icon BOOLEAN NOT NULL DEFAULT FALSE,
 can_customize_cover BOOLEAN NOT NULL DEFAULT FALSE,
 can_customize_font BOOLEAN NOT NULL DEFAULT FALSE,
 can_use_ai BOOLEAN NOT NULL DEFAULT FALSE,
 can_rollback BOOLEAN NOT NULL DEFAULT FALSE,
 can_remove_platform_branding BOOLEAN NOT NULL DEFAULT FALSE,
 can_use_custom_domain BOOLEAN NOT NULL DEFAULT FALSE,
 can_publish_public_profile BOOLEAN NOT NULL DEFAULT FALSE,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS business_unit_brand_subscriptions (
 id VARCHAR(36) PRIMARY KEY,
 business_unit_id VARCHAR(36) NOT NULL REFERENCES business_units(id) ON DELETE CASCADE,
 plan_code VARCHAR(40) NOT NULL REFERENCES brand_commercial_plans(code),
 status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
 source_subscription_id VARCHAR(36),
 current_period_start TIMESTAMP,
 current_period_end TIMESTAMP,
 admin_override BOOLEAN NOT NULL DEFAULT FALSE,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE (business_unit_id)
);

CREATE INDEX IF NOT EXISTS idx_bu_brand_subscription_plan ON business_unit_brand_subscriptions(plan_code);
CREATE INDEX IF NOT EXISTS idx_bu_brand_subscription_status ON business_unit_brand_subscriptions(status);

CREATE TABLE IF NOT EXISTS custom_domains (
 id VARCHAR(36) PRIMARY KEY,
 business_unit_id VARCHAR(36) NOT NULL REFERENCES business_units(id) ON DELETE CASCADE,
 hostname VARCHAR(255) NOT NULL UNIQUE,
 status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
 verification_token VARCHAR(120),
 verified_at TIMESTAMP,
 ssl_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE (business_unit_id)
);

INSERT INTO brand_commercial_plans
(id,code,name,description,can_customize_colors,can_customize_logo,can_customize_icon,can_customize_cover,can_customize_font,can_use_ai,can_rollback,can_remove_platform_branding,can_use_custom_domain,can_publish_public_profile)
VALUES
('brand-essential','ESSENTIAL','Essencial','Identidade profissional com cores e nome do aplicativo.',TRUE,FALSE,FALSE,FALSE,FALSE,FALSE,FALSE,FALSE,FALSE,TRUE),
('brand-pro','PRO','Profissional','Marca personalizada com mídia, histórico e sugestões visuais.',TRUE,TRUE,TRUE,TRUE,TRUE,TRUE,TRUE,FALSE,FALSE,TRUE),
('brand-premium','PREMIUM','Premium','White label avançado com domínio personalizado e remoção da marca da plataforma.',TRUE,TRUE,TRUE,TRUE,TRUE,TRUE,TRUE,TRUE,TRUE,TRUE)
ON CONFLICT (code) DO UPDATE SET
 name=EXCLUDED.name,
 description=EXCLUDED.description,
 can_customize_colors=EXCLUDED.can_customize_colors,
 can_customize_logo=EXCLUDED.can_customize_logo,
 can_customize_icon=EXCLUDED.can_customize_icon,
 can_customize_cover=EXCLUDED.can_customize_cover,
 can_customize_font=EXCLUDED.can_customize_font,
 can_use_ai=EXCLUDED.can_use_ai,
 can_rollback=EXCLUDED.can_rollback,
 can_remove_platform_branding=EXCLUDED.can_remove_platform_branding,
 can_use_custom_domain=EXCLUDED.can_use_custom_domain,
 can_publish_public_profile=EXCLUDED.can_publish_public_profile;

INSERT INTO business_unit_brand_subscriptions (id,business_unit_id,plan_code,status)
SELECT md5(random()::text || clock_timestamp()::text || b.id),b.id,'ESSENTIAL','ACTIVE'
FROM business_units b
WHERE b.active=true
ON CONFLICT (business_unit_id) DO NOTHING;

CREATE OR REPLACE FUNCTION set_bu_brand_subscription_modified_date() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN NEW.last_modified_date=CURRENT_TIMESTAMP; RETURN NEW; END $$;
DROP TRIGGER IF EXISTS trg_bu_brand_subscription_modified ON business_unit_brand_subscriptions;
CREATE TRIGGER trg_bu_brand_subscription_modified BEFORE UPDATE ON business_unit_brand_subscriptions FOR EACH ROW EXECUTE FUNCTION set_bu_brand_subscription_modified_date();

CREATE OR REPLACE FUNCTION set_custom_domain_modified_date() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN NEW.last_modified_date=CURRENT_TIMESTAMP; RETURN NEW; END $$;
DROP TRIGGER IF EXISTS trg_custom_domain_modified ON custom_domains;
CREATE TRIGGER trg_custom_domain_modified BEFORE UPDATE ON custom_domains FOR EACH ROW EXECUTE FUNCTION set_custom_domain_modified_date();
