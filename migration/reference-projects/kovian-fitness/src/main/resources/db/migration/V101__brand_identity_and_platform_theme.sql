CREATE TABLE IF NOT EXISTS brand_identities (
 id VARCHAR(36) PRIMARY KEY,
 business_unit_id VARCHAR(36) NOT NULL REFERENCES business_units(id) ON DELETE CASCADE,
 display_name VARCHAR(180) NOT NULL,
 logo_url VARCHAR(500), icon_url VARCHAR(500), cover_url VARCHAR(500),
 primary_color VARCHAR(20) NOT NULL DEFAULT '#0f766e',
 secondary_color VARCHAR(20) NOT NULL DEFAULT '#115e59',
 accent_color VARCHAR(20) NOT NULL DEFAULT '#14b8a6',
 background_color VARCHAR(20) NOT NULL DEFAULT '#f8fafc',
 surface_color VARCHAR(20) NOT NULL DEFAULT '#ffffff',
 text_color VARCHAR(20) NOT NULL DEFAULT '#0f172a',
 muted_text_color VARCHAR(20) NOT NULL DEFAULT '#64748b',
 theme_mode VARCHAR(20) NOT NULL DEFAULT 'LIGHT',
 radius_scale VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
 font_family VARCHAR(80) NOT NULL DEFAULT 'Inter',
 powered_by_visible BOOLEAN NOT NULL DEFAULT TRUE,
 ai_generated BOOLEAN NOT NULL DEFAULT FALSE,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE (business_unit_id)
);
CREATE INDEX IF NOT EXISTS idx_brand_identity_unit ON brand_identities(business_unit_id);
CREATE TABLE IF NOT EXISTS platform_brand_settings (
 id VARCHAR(20) PRIMARY KEY, display_name VARCHAR(180) NOT NULL,
 logo_url VARCHAR(500), icon_url VARCHAR(500),
 primary_color VARCHAR(20) NOT NULL DEFAULT '#0f766e',
 secondary_color VARCHAR(20) NOT NULL DEFAULT '#115e59',
 accent_color VARCHAR(20) NOT NULL DEFAULT '#14b8a6',
 background_color VARCHAR(20) NOT NULL DEFAULT '#f8fafc',
 surface_color VARCHAR(20) NOT NULL DEFAULT '#ffffff',
 text_color VARCHAR(20) NOT NULL DEFAULT '#0f172a',
 theme_mode VARCHAR(20) NOT NULL DEFAULT 'LIGHT',
 powered_by_visible BOOLEAN NOT NULL DEFAULT TRUE,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
INSERT INTO platform_brand_settings(id,display_name) VALUES('default','FitHub') ON CONFLICT (id) DO NOTHING;
CREATE OR REPLACE FUNCTION set_brand_modified_date() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN NEW.last_modified_date=CURRENT_TIMESTAMP; RETURN NEW; END $$;
DROP TRIGGER IF EXISTS trg_brand_identity_modified ON brand_identities;
CREATE TRIGGER trg_brand_identity_modified BEFORE UPDATE ON brand_identities FOR EACH ROW EXECUTE FUNCTION set_brand_modified_date();
DROP TRIGGER IF EXISTS trg_platform_brand_modified ON platform_brand_settings;
CREATE TRIGGER trg_platform_brand_modified BEFORE UPDATE ON platform_brand_settings FOR EACH ROW EXECUTE FUNCTION set_brand_modified_date();
