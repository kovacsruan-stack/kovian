-- Final schema alignment for legacy entities and Knowledge Engine.
ALTER TABLE extra_workouts
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(255),
    ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(255);
UPDATE extra_workouts
SET created_date = COALESCE(created_date, CURRENT_TIMESTAMP),
    created_by = COALESCE(created_by, 'SYSTEM');
ALTER TABLE extra_workouts
    ALTER COLUMN created_date SET NOT NULL,
    ALTER COLUMN created_by SET NOT NULL;

ALTER TABLE fitness_assessments
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(255),
    ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(255);
UPDATE fitness_assessments
SET created_date = COALESCE(created_date, CURRENT_TIMESTAMP),
    created_by = COALESCE(created_by, 'SYSTEM');
ALTER TABLE fitness_assessments
    ALTER COLUMN created_date SET NOT NULL,
    ALTER COLUMN created_by SET NOT NULL;
ALTER TABLE fitness_assessments
    ALTER COLUMN height_cm TYPE DOUBLE PRECISION USING height_cm::double precision,
    ALTER COLUMN weight_kg TYPE DOUBLE PRECISION USING weight_kg::double precision,
    ALTER COLUMN body_fat_percentage TYPE DOUBLE PRECISION USING body_fat_percentage::double precision,
    ALTER COLUMN muscle_mass_kg TYPE DOUBLE PRECISION USING muscle_mass_kg::double precision,
    ALTER COLUMN flexibility_score TYPE DOUBLE PRECISION USING flexibility_score::double precision,
    ALTER COLUMN resistance_score TYPE DOUBLE PRECISION USING resistance_score::double precision,
    ALTER COLUMN strength_score TYPE DOUBLE PRECISION USING strength_score::double precision,
    ALTER COLUMN neuromotor_result TYPE DOUBLE PRECISION USING neuromotor_result::double precision;

ALTER TABLE workout_feedbacks
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(255),
    ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(255);
UPDATE workout_feedbacks
SET created_date = COALESCE(created_date, CURRENT_TIMESTAMP),
    created_by = COALESCE(created_by, 'SYSTEM');
ALTER TABLE workout_feedbacks
    ALTER COLUMN created_date SET NOT NULL,
    ALTER COLUMN created_by SET NOT NULL;

ALTER TABLE sales_pages
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(255),
    ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(255);
UPDATE sales_pages
SET created_date = COALESCE(created_date, CURRENT_TIMESTAMP),
    created_by = COALESCE(created_by, 'SYSTEM');
ALTER TABLE sales_pages
    ALTER COLUMN created_date SET NOT NULL,
    ALTER COLUMN created_by SET NOT NULL;

DO $$
DECLARE
    fk RECORD;
BEGIN
    FOR fk IN
        SELECT c.conrelid::regclass AS table_name, c.conname AS constraint_name
        FROM pg_constraint c
        WHERE c.contype = 'f'
          AND (
              c.conrelid::regclass::text IN (
                  'knowledge_sources','knowledge_documents','knowledge_chunks','knowledge_evidence',
                  'knowledge_chunk_concepts','knowledge_applicability','knowledge_restrictions','knowledge_relations'
              )
              OR c.confrelid::regclass::text IN (
                  'knowledge_sources','knowledge_documents','knowledge_chunks','knowledge_evidence',
                  'knowledge_chunk_concepts','knowledge_applicability','knowledge_restrictions','knowledge_relations'
              )
          )
    LOOP
        EXECUTE format('ALTER TABLE %s DROP CONSTRAINT IF EXISTS %I', fk.table_name, fk.constraint_name);
    END LOOP;
END $$;

ALTER TABLE knowledge_sources
    ADD COLUMN IF NOT EXISTS title VARCHAR(200),
    ADD COLUMN IF NOT EXISTS external_url VARCHAR(2000),
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(36),
    ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(36);

ALTER TABLE knowledge_documents
    ADD COLUMN IF NOT EXISTS version VARCHAR(120),
    ADD COLUMN IF NOT EXISTS abstract_text TEXT,
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(36),
    ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(36);

ALTER TABLE knowledge_chunks
    ADD COLUMN IF NOT EXISTS chunk_index INTEGER,
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(36),
    ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(36),
    ADD COLUMN IF NOT EXISTS page_start INTEGER,
    ADD COLUMN IF NOT EXISTS page_end INTEGER,
    ADD COLUMN IF NOT EXISTS concept VARCHAR(200),
    ADD COLUMN IF NOT EXISTS applicability TEXT,
    ADD COLUMN IF NOT EXISTS citation_text VARCHAR(1000);

ALTER TABLE knowledge_relations
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(36),
    ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(36);

ALTER TABLE knowledge_sources
    ALTER COLUMN id TYPE VARCHAR(36) USING id::text;

ALTER TABLE knowledge_documents
    ALTER COLUMN id TYPE VARCHAR(36) USING id::text,
    ALTER COLUMN source_id TYPE VARCHAR(36) USING source_id::text,
    ALTER COLUMN supersedes_document_id TYPE VARCHAR(36) USING supersedes_document_id::text;

ALTER TABLE knowledge_chunks
    ALTER COLUMN id TYPE VARCHAR(36) USING id::text,
    ALTER COLUMN document_id TYPE VARCHAR(36) USING document_id::text;

ALTER TABLE knowledge_evidence
    ALTER COLUMN chunk_id TYPE VARCHAR(36) USING chunk_id::text;

ALTER TABLE knowledge_chunk_concepts
    ALTER COLUMN chunk_id TYPE VARCHAR(36) USING chunk_id::text;

ALTER TABLE knowledge_applicability
    ALTER COLUMN chunk_id TYPE VARCHAR(36) USING chunk_id::text;

ALTER TABLE knowledge_restrictions
    ALTER COLUMN chunk_id TYPE VARCHAR(36) USING chunk_id::text;

ALTER TABLE knowledge_relations
    ALTER COLUMN id TYPE VARCHAR(36) USING id::text,
    ALTER COLUMN from_chunk_id TYPE VARCHAR(36) USING from_chunk_id::text,
    ALTER COLUMN to_chunk_id TYPE VARCHAR(36) USING to_chunk_id::text;

UPDATE knowledge_sources
SET title = COALESCE(NULLIF(title, ''), NULLIF(name, ''), 'Knowledge Source'),
    external_url = COALESCE(external_url, url),
    created_by = COALESCE(created_by, 'SYSTEM'),
    last_modified_by = COALESCE(last_modified_by, 'SYSTEM');

UPDATE knowledge_documents
SET version = COALESCE(version, version_label),
    abstract_text = COALESCE(abstract_text, summary),
    created_by = COALESCE(created_by, 'SYSTEM'),
    last_modified_by = COALESCE(last_modified_by, 'SYSTEM');

WITH numbered AS (
    SELECT id,
           ROW_NUMBER() OVER (PARTITION BY document_id ORDER BY id) - 1 AS seq
    FROM knowledge_chunks
    WHERE chunk_index IS NULL
)
UPDATE knowledge_chunks kc
SET chunk_index = n.seq,
    created_by = COALESCE(kc.created_by, 'SYSTEM'),
    last_modified_by = COALESCE(kc.last_modified_by, 'SYSTEM')
FROM numbered n
WHERE kc.id = n.id;

UPDATE knowledge_chunks
SET created_by = COALESCE(created_by, 'SYSTEM'),
    last_modified_by = COALESCE(last_modified_by, 'SYSTEM');

UPDATE knowledge_relations
SET created_by = COALESCE(created_by, 'SYSTEM'),
    last_modified_by = COALESCE(last_modified_by, 'SYSTEM');

ALTER TABLE knowledge_sources
    ALTER COLUMN title SET NOT NULL,
    ALTER COLUMN created_by SET NOT NULL;

ALTER TABLE knowledge_documents
    ALTER COLUMN created_by SET NOT NULL;

ALTER TABLE knowledge_chunks
    ALTER COLUMN chunk_index SET NOT NULL,
    ALTER COLUMN created_by SET NOT NULL;

ALTER TABLE knowledge_relations
    ALTER COLUMN created_by SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'uq_knowledge_chunk_document_index'
    ) THEN
        ALTER TABLE knowledge_chunks
            ADD CONSTRAINT uq_knowledge_chunk_document_index UNIQUE(document_id, chunk_index);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'ck_knowledge_chunk_index'
    ) THEN
        ALTER TABLE knowledge_chunks
            ADD CONSTRAINT ck_knowledge_chunk_index CHECK(chunk_index >= 0);
    END IF;
END $$;

ALTER TABLE knowledge_documents
    ADD CONSTRAINT fk_knowledge_documents_source
    FOREIGN KEY (source_id) REFERENCES knowledge_sources(id),
    ADD CONSTRAINT fk_knowledge_document_supersedes
    FOREIGN KEY (supersedes_document_id) REFERENCES knowledge_documents(id);

ALTER TABLE knowledge_chunks
    ADD CONSTRAINT fk_knowledge_chunks_document
    FOREIGN KEY (document_id) REFERENCES knowledge_documents(id);

ALTER TABLE knowledge_evidence
    ADD CONSTRAINT fk_knowledge_evidence_chunk
    FOREIGN KEY (chunk_id) REFERENCES knowledge_chunks(id);

ALTER TABLE knowledge_chunk_concepts
    ADD CONSTRAINT fk_knowledge_chunk_concepts_chunk
    FOREIGN KEY (chunk_id) REFERENCES knowledge_chunks(id) ON DELETE CASCADE;

ALTER TABLE knowledge_applicability
    ADD CONSTRAINT fk_knowledge_applicability_chunk
    FOREIGN KEY (chunk_id) REFERENCES knowledge_chunks(id) ON DELETE CASCADE;

ALTER TABLE knowledge_restrictions
    ADD CONSTRAINT fk_knowledge_restrictions_chunk
    FOREIGN KEY (chunk_id) REFERENCES knowledge_chunks(id) ON DELETE CASCADE;

ALTER TABLE knowledge_relations
    ADD CONSTRAINT fk_knowledge_relations_from_chunk
    FOREIGN KEY (from_chunk_id) REFERENCES knowledge_chunks(id),
    ADD CONSTRAINT fk_knowledge_relations_to_chunk
    FOREIGN KEY (to_chunk_id) REFERENCES knowledge_chunks(id);
