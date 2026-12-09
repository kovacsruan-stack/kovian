CREATE TABLE ai_knowledge_sources (
    id VARCHAR(36) PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    source_type VARCHAR(30) NOT NULL,
    author VARCHAR(200),
    publisher VARCHAR(200),
    publication_year INTEGER,
    edition VARCHAR(100),
    language VARCHAR(20) NOT NULL DEFAULT 'pt-BR',
    external_url VARCHAR(1000),
    license_note VARCHAR(500),
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP NOT NULL,
    created_by VARCHAR(36) NOT NULL,
    last_modified_by VARCHAR(36),
    version BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE ai_knowledge_documents (
    id VARCHAR(36) PRIMARY KEY,
    source_id VARCHAR(36) NOT NULL REFERENCES ai_knowledge_sources(id),
    title VARCHAR(300) NOT NULL,
    document_type VARCHAR(30) NOT NULL,
    chapter VARCHAR(200),
    section VARCHAR(300),
    page_start INTEGER,
    page_end INTEGER,
    content TEXT NOT NULL,
    content_hash VARCHAR(128) NOT NULL,
    language VARCHAR(20) NOT NULL DEFAULT 'pt-BR',
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP NOT NULL,
    created_by VARCHAR(36) NOT NULL,
    last_modified_by VARCHAR(36),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_ai_knowledge_document_hash UNIQUE (content_hash)
);

CREATE TABLE ai_knowledge_chunks (
    id VARCHAR(36) PRIMARY KEY,
    document_id VARCHAR(36) NOT NULL REFERENCES ai_knowledge_documents(id),
    chunk_index INTEGER NOT NULL,
    content TEXT NOT NULL,
    content_hash VARCHAR(128) NOT NULL,
    page_number INTEGER,
    section VARCHAR(300),
    embedding_json TEXT,
    embedding_model VARCHAR(120),
    token_count INTEGER,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP NOT NULL,
    created_by VARCHAR(36) NOT NULL,
    last_modified_by VARCHAR(36),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_ai_knowledge_chunk UNIQUE (document_id, chunk_index),
    CONSTRAINT uq_ai_knowledge_chunk_hash UNIQUE (content_hash)
);

CREATE TABLE ai_knowledge_retrieval_audits (
    id VARCHAR(36) PRIMARY KEY,
    query_text VARCHAR(2000) NOT NULL,
    client_id VARCHAR(36),
    actor_id VARCHAR(36),
    correlation_id VARCHAR(80) NOT NULL,
    chunk_id VARCHAR(36) REFERENCES ai_knowledge_chunks(id),
    rank_position INTEGER,
    retrieval_method VARCHAR(40) NOT NULL,
    score DOUBLE PRECISION,
    used_in_response BOOLEAN NOT NULL DEFAULT FALSE,
    created_date TIMESTAMP NOT NULL,
    created_by VARCHAR(36) NOT NULL,
    last_modified_date TIMESTAMP,
    last_modified_by VARCHAR(36)
);

CREATE INDEX idx_ai_knowledge_sources_status ON ai_knowledge_sources(status);
CREATE INDEX idx_ai_knowledge_documents_source ON ai_knowledge_documents(source_id);
CREATE INDEX idx_ai_knowledge_documents_status ON ai_knowledge_documents(status);
CREATE INDEX idx_ai_knowledge_chunks_document ON ai_knowledge_chunks(document_id, chunk_index);
CREATE INDEX idx_ai_knowledge_chunks_status ON ai_knowledge_chunks(status);
CREATE INDEX idx_ai_knowledge_retrieval_created ON ai_knowledge_retrieval_audits(created_date DESC);
CREATE INDEX idx_ai_knowledge_retrieval_correlation ON ai_knowledge_retrieval_audits(correlation_id);
CREATE INDEX idx_ai_knowledge_retrieval_client ON ai_knowledge_retrieval_audits(client_id, created_date DESC);
