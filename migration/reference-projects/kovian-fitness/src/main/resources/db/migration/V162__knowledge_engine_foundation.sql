CREATE TABLE IF NOT EXISTS knowledge_sources (
 id VARCHAR(36) PRIMARY KEY,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 created_by VARCHAR(36),
 last_modified_by VARCHAR(36),
 title VARCHAR(200) NOT NULL,
 source_type VARCHAR(60) NOT NULL,
 authors VARCHAR(500),
 publication_year INTEGER,
 publisher VARCHAR(1000),
 external_url VARCHAR(2000),
 license VARCHAR(120),
 description TEXT,
 active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX IF NOT EXISTS idx_knowledge_source_type ON knowledge_sources(source_type);
CREATE INDEX IF NOT EXISTS idx_knowledge_source_active ON knowledge_sources(active);

CREATE TABLE IF NOT EXISTS knowledge_documents (
 id VARCHAR(36) PRIMARY KEY,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 created_by VARCHAR(36),
 last_modified_by VARCHAR(36),
 source_id VARCHAR(36) NOT NULL REFERENCES knowledge_sources(id),
 title VARCHAR(300) NOT NULL,
 document_type VARCHAR(80),
 version VARCHAR(120),
 content_hash VARCHAR(128),
 abstract_text TEXT,
 active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX IF NOT EXISTS idx_knowledge_document_source ON knowledge_documents(source_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_document_active ON knowledge_documents(active);

CREATE TABLE IF NOT EXISTS knowledge_chunks (
 id VARCHAR(36) PRIMARY KEY,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 created_by VARCHAR(36),
 last_modified_by VARCHAR(36),
 document_id VARCHAR(36) NOT NULL REFERENCES knowledge_documents(id),
 chunk_index INTEGER NOT NULL,
 content TEXT NOT NULL,
 page_start INTEGER,
 page_end INTEGER,
 concept VARCHAR(200),
 evidence_level VARCHAR(40),
 applicability TEXT,
 limitations TEXT,
 citation_text VARCHAR(1000),
 active BOOLEAN NOT NULL DEFAULT TRUE,
 CONSTRAINT uq_knowledge_chunk_document_index UNIQUE(document_id,chunk_index),
 CONSTRAINT ck_knowledge_chunk_index CHECK(chunk_index >= 0)
);

ALTER TABLE knowledge_chunks
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(36),
    ADD COLUMN IF NOT EXISTS last_modified_date TIMESTAMP,
    ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(36),
    ADD COLUMN IF NOT EXISTS page_start INTEGER,
    ADD COLUMN IF NOT EXISTS page_end INTEGER,
    ADD COLUMN IF NOT EXISTS concept VARCHAR(200),
    ADD COLUMN IF NOT EXISTS applicability TEXT,
    ADD COLUMN IF NOT EXISTS citation_text VARCHAR(1000);

CREATE INDEX IF NOT EXISTS idx_knowledge_chunk_document ON knowledge_chunks(document_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_chunk_concept ON knowledge_chunks(concept);

CREATE TABLE IF NOT EXISTS knowledge_relations (
 id UUID PRIMARY KEY,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 created_by VARCHAR(36),
 last_modified_by VARCHAR(36),
 from_chunk_id UUID NOT NULL REFERENCES knowledge_chunks(id),
 to_chunk_id UUID NOT NULL REFERENCES knowledge_chunks(id),
 relation_type VARCHAR(60) NOT NULL,
 rationale VARCHAR(1000),
 CONSTRAINT uq_knowledge_relation UNIQUE(from_chunk_id,to_chunk_id,relation_type),
 CONSTRAINT ck_knowledge_relation_no_self CHECK(from_chunk_id <> to_chunk_id)
);

CREATE INDEX IF NOT EXISTS idx_knowledge_relation_from ON knowledge_relations(from_chunk_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_relation_to ON knowledge_relations(to_chunk_id);
