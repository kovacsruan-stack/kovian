-- Block 48: provider-neutral object storage metadata for S3-compatible providers.
CREATE TABLE storage_objects (
 id VARCHAR(36) PRIMARY KEY,
 business_unit_id VARCHAR(36) REFERENCES business_units(id) ON DELETE CASCADE,
 owner_user_id VARCHAR(36) REFERENCES users(id) ON DELETE SET NULL,
 entity_type VARCHAR(50),
 entity_id VARCHAR(36),
 object_type VARCHAR(40) NOT NULL,
 object_key VARCHAR(700) NOT NULL UNIQUE,
 bucket_name VARCHAR(180) NOT NULL,
 provider VARCHAR(30) NOT NULL,
 original_filename VARCHAR(255),
 content_type VARCHAR(180) NOT NULL,
 size_bytes BIGINT,
 checksum_sha256 VARCHAR(64),
 status VARCHAR(20) NOT NULL DEFAULT 'UPLOADING',
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 completed_date TIMESTAMP,
 expires_at TIMESTAMP,
 created_by VARCHAR(255),
 last_modified_by VARCHAR(255),
 CONSTRAINT ck_storage_object_type CHECK (object_type IN ('EXERCISE_VIDEO','EXERCISE_IMAGE','STUDENT_PROFILE','STUDENT_ASSESSMENT','STUDENT_DOCUMENT','TRAINER_PROFILE','TRAINER_DOCUMENT','CONTENT_VIDEO','CONTENT_IMAGE','CONTENT_DOCUMENT','MESSAGE_ATTACHMENT','OTHER')),
 CONSTRAINT ck_storage_provider CHECK (provider IN ('R2','S3','LOCAL')),
 CONSTRAINT ck_storage_status CHECK (status IN ('UPLOADING','READY','FAILED','DELETED')),
 CONSTRAINT ck_storage_size CHECK (size_bytes IS NULL OR size_bytes >= 0)
);
CREATE INDEX idx_storage_objects_unit ON storage_objects(business_unit_id,status,created_date DESC);
CREATE INDEX idx_storage_objects_owner ON storage_objects(owner_user_id,status,created_date DESC);
CREATE INDEX idx_storage_objects_entity ON storage_objects(entity_type,entity_id,status);
CREATE INDEX idx_storage_objects_expiry ON storage_objects(expires_at) WHERE expires_at IS NOT NULL;

ALTER TABLE exercise_media
    ADD COLUMN IF NOT EXISTS storage_object_id VARCHAR(36),
    ADD COLUMN IF NOT EXISTS sort_order INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(255),
    ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(255);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_exercise_media_storage_object'
    ) THEN
        ALTER TABLE exercise_media
            ADD CONSTRAINT fk_exercise_media_storage_object
            FOREIGN KEY (storage_object_id) REFERENCES storage_objects(id) ON DELETE CASCADE;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_exercise_media_type'
    ) THEN
        ALTER TABLE exercise_media
            ADD CONSTRAINT ck_exercise_media_type
            CHECK (media_type IN ('VIDEO','IMAGE'));
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'uq_exercise_media_object'
    ) THEN
        ALTER TABLE exercise_media
            ADD CONSTRAINT uq_exercise_media_object UNIQUE (storage_object_id);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_exercise_media_exercise ON exercise_media(exercise_id,sort_order,id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_exercise_media_primary
    ON exercise_media(exercise_id,media_type) WHERE is_primary = TRUE;

CREATE OR REPLACE FUNCTION set_storage_object_modified_date() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN NEW.last_modified_date=CURRENT_TIMESTAMP; RETURN NEW; END $$;
DROP TRIGGER IF EXISTS trg_storage_object_modified ON storage_objects;
CREATE TRIGGER trg_storage_object_modified BEFORE UPDATE ON storage_objects FOR EACH ROW EXECUTE FUNCTION set_storage_object_modified_date();

CREATE OR REPLACE FUNCTION set_exercise_media_modified_date() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN NEW.last_modified_date=CURRENT_TIMESTAMP; RETURN NEW; END $$;
DROP TRIGGER IF EXISTS trg_exercise_media_modified ON exercise_media;
CREATE TRIGGER trg_exercise_media_modified BEFORE UPDATE ON exercise_media FOR EACH ROW EXECUTE FUNCTION set_exercise_media_modified_date();
