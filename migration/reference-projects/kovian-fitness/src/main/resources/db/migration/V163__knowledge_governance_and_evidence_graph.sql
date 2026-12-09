ALTER TABLE knowledge_documents
    ADD COLUMN IF NOT EXISTS supersedes_document_id UUID,
    ADD COLUMN IF NOT EXISTS status VARCHAR(30) NOT NULL DEFAULT 'DRAFT';

ALTER TABLE knowledge_documents
    ADD CONSTRAINT fk_knowledge_document_supersedes
    FOREIGN KEY (supersedes_document_id) REFERENCES knowledge_documents(id);

ALTER TABLE knowledge_relations
    ADD COLUMN IF NOT EXISTS status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    ADD COLUMN IF NOT EXISTS confidence NUMERIC(5,2);

CREATE INDEX IF NOT EXISTS idx_knowledge_document_status ON knowledge_documents(status);
CREATE INDEX IF NOT EXISTS idx_knowledge_relation_status ON knowledge_relations(status);

ALTER TABLE knowledge_relations
    ADD CONSTRAINT ck_knowledge_relation_confidence
    CHECK (confidence IS NULL OR (confidence >= 0 AND confidence <= 1));
