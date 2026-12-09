CREATE TABLE IF NOT EXISTS knowledge_citations (
    id UUID PRIMARY KEY,
    chunk_id UUID NOT NULL REFERENCES knowledge_chunks(id) ON DELETE CASCADE,
    citation_label VARCHAR(500) NOT NULL,
    locator VARCHAR(500),
    quote_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    source_url TEXT,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS knowledge_safety_rules (
    id UUID PRIMARY KEY,
    concept_id UUID REFERENCES knowledge_concepts(id) ON DELETE SET NULL,
    condition VARCHAR(160),
    population_type VARCHAR(60),
    age_min INTEGER,
    age_max INTEGER,
    rule_type VARCHAR(60) NOT NULL,
    severity VARCHAR(30) NOT NULL,
    rule TEXT NOT NULL,
    action VARCHAR(255),
    referral_required BOOLEAN NOT NULL DEFAULT FALSE,
    evidence_id UUID REFERENCES knowledge_evidence(id),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_knowledge_safety_condition ON knowledge_safety_rules(condition, population_type, age_min, age_max, active);
CREATE INDEX IF NOT EXISTS idx_knowledge_citations_chunk ON knowledge_citations(chunk_id);

INSERT INTO knowledge_safety_rules
(id,condition,population_type,rule_type,severity,rule,action,referral_required,active)
VALUES
('70000000-0000-0000-0000-000000000001','cardiovascular condition','ADULT','CONTEXT_REQUIRED','HIGH','Não gerar recomendação específica apenas a partir do nome da condição. Exigir contexto clínico/profissional e evidência específica.','Revisão profissional e, quando indicado, encaminhamento para avaliação de saúde.',TRUE,TRUE),
('70000000-0000-0000-0000-000000000002','pregnancy','ADULT','CONTEXT_REQUIRED','HIGH','Exigir contexto específico da gestação e fonte apropriada antes de recomendações individualizadas.','Revisão profissional e referência específica para gestação.',TRUE,TRUE),
('70000000-0000-0000-0000-000000000003','acute symptom','MULTI_POPULATION','STOP_AND_REVIEW','CRITICAL','Sintomas agudos ou sinais de alerta não devem ser transformados automaticamente em prescrição pela IA.','Interromper geração prescritiva e encaminhar para avaliação adequada.',TRUE,TRUE)
ON CONFLICT (id) DO NOTHING;