ALTER TABLE trainer_profiles ADD COLUMN IF NOT EXISTS profile_photo_url VARCHAR(1000);
ALTER TABLE trainer_profiles ADD COLUMN IF NOT EXISTS cover_photo_url VARCHAR(1000);
ALTER TABLE trainer_profiles ADD COLUMN IF NOT EXISTS public_headline VARCHAR(180);
ALTER TABLE trainer_profiles ADD COLUMN IF NOT EXISTS public_cta_label VARCHAR(80);
ALTER TABLE trainer_profiles ADD COLUMN IF NOT EXISTS public_cta_url VARCHAR(500);

CREATE TABLE brand_identity_versions (
 id VARCHAR(36) PRIMARY KEY,
 business_unit_id VARCHAR(36) NOT NULL,
 version_number INTEGER NOT NULL,
 snapshot_json TEXT NOT NULL,
 created_date TIMESTAMP,
 created_by VARCHAR(100),
 CONSTRAINT fk_brand_version_unit FOREIGN KEY (business_unit_id) REFERENCES business_units(id)
);
CREATE UNIQUE INDEX uk_brand_version_unit_number ON brand_identity_versions(business_unit_id,version_number);
CREATE INDEX idx_brand_version_unit_date ON brand_identity_versions(business_unit_id,created_date DESC);