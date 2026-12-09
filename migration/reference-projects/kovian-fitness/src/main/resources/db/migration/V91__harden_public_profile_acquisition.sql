-- White-label public profile and acquisition invariants.
ALTER TABLE public_trainer_profiles ADD COLUMN IF NOT EXISTS logo_url VARCHAR(1000);
ALTER TABLE public_trainer_profiles ADD COLUMN IF NOT EXISTS primary_color VARCHAR(20);
ALTER TABLE public_trainer_profiles ADD COLUMN IF NOT EXISTS secondary_color VARCHAR(20);

DO $$
BEGIN
 IF EXISTS(SELECT 1 FROM public_trainer_profiles WHERE btrim(slug)='' OR slug !~ '^[a-z0-9][a-z0-9-]*$')
 THEN RAISE EXCEPTION 'Invalid public trainer slug'; END IF;
 IF EXISTS(SELECT 1 FROM public_trainer_profiles WHERE primary_color IS NOT NULL AND primary_color !~ '^#[0-9A-Fa-f]{6}$')
 THEN RAISE EXCEPTION 'Invalid primary color'; END IF;
 IF EXISTS(SELECT 1 FROM public_trainer_profiles WHERE secondary_color IS NOT NULL AND secondary_color !~ '^#[0-9A-Fa-f]{6}$')
 THEN RAISE EXCEPTION 'Invalid secondary color'; END IF;
END $$;

ALTER TABLE public_trainer_profiles ADD CONSTRAINT ck_public_profile_slug_format CHECK (slug ~ '^[a-z0-9][a-z0-9-]*$') NOT VALID;
ALTER TABLE public_trainer_profiles VALIDATE CONSTRAINT ck_public_profile_slug_format;

ALTER TABLE public_trainer_profiles ADD CONSTRAINT ck_public_profile_primary_color CHECK (primary_color IS NULL OR primary_color ~ '^#[0-9A-Fa-f]{6}$') NOT VALID;
ALTER TABLE public_trainer_profiles VALIDATE CONSTRAINT ck_public_profile_primary_color;

ALTER TABLE public_trainer_profiles ADD CONSTRAINT ck_public_profile_secondary_color CHECK (secondary_color IS NULL OR secondary_color ~ '^#[0-9A-Fa-f]{6}$') NOT VALID;
ALTER TABLE public_trainer_profiles VALIDATE CONSTRAINT ck_public_profile_secondary_color;

CREATE UNIQUE INDEX IF NOT EXISTS uq_public_profile_slug_ci ON public_trainer_profiles(lower(slug));
CREATE INDEX IF NOT EXISTS idx_public_profile_published ON public_trainer_profiles(published,trainer_id);
CREATE INDEX IF NOT EXISTS idx_digital_products_trainer_active ON digital_products(trainer_id,active,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_growth_leads_source ON growth_leads(trainer_id,source,created_date DESC);
