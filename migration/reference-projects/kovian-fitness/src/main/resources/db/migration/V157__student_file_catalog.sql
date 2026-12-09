-- Block 49: student file catalog metadata over object storage.
CREATE TABLE student_files (
 id VARCHAR(36) PRIMARY KEY,
 client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
 storage_object_id VARCHAR(36) NOT NULL REFERENCES storage_objects(id) ON DELETE CASCADE,
 category VARCHAR(30) NOT NULL,
 title VARCHAR(180),
 description TEXT,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 created_by VARCHAR(255),
 last_modified_by VARCHAR(255),
 CONSTRAINT uq_student_file_storage UNIQUE(storage_object_id),
 CONSTRAINT ck_student_file_category CHECK(category IN ('PROFILE','ASSESSMENT','DOCUMENT','MEDICAL','CONTRACT','OTHER'))
);
CREATE INDEX idx_student_files_client_date ON student_files(client_id,created_date DESC);
CREATE INDEX idx_student_files_client_category ON student_files(client_id,category,created_date DESC);
CREATE OR REPLACE FUNCTION set_student_file_modified_date() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN NEW.last_modified_date=CURRENT_TIMESTAMP; RETURN NEW; END $$;
DROP TRIGGER IF EXISTS trg_student_file_modified ON student_files;
CREATE TRIGGER trg_student_file_modified BEFORE UPDATE ON student_files FOR EACH ROW EXECUTE FUNCTION set_student_file_modified_date();

CREATE OR REPLACE FUNCTION enforce_student_file_storage_integrity() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE storage_client VARCHAR(36);
BEGIN
 SELECT entity_id INTO storage_client FROM storage_objects WHERE id=NEW.storage_object_id;
 IF storage_client IS NULL OR storage_client<>NEW.client_id THEN
   RAISE EXCEPTION 'Student file storage object must belong to the same client';
 END IF;
 RETURN NEW;
END $$;
DROP TRIGGER IF EXISTS trg_student_file_storage_integrity ON student_files;
CREATE TRIGGER trg_student_file_storage_integrity
BEFORE INSERT OR UPDATE ON student_files FOR EACH ROW EXECUTE FUNCTION enforce_student_file_storage_integrity();
