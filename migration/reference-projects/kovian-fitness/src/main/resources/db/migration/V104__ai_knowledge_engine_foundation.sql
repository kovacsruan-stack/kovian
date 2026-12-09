CREATE TABLE IF NOT EXISTS knowledge_sources (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    source_type VARCHAR(40) NOT NULL,
    authors TEXT,
    publication_year INTEGER,
    publisher VARCHAR(255),
    url TEXT,
    license TEXT,
    description TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS knowledge_documents (
    id UUID PRIMARY KEY,
    source_id UUID NOT NULL REFERENCES knowledge_sources(id),
    title VARCHAR(500) NOT NULL,
    document_type VARCHAR(40) NOT NULL,
    version_label VARCHAR(100),
    language VARCHAR(20) NOT NULL DEFAULT 'pt-BR',
    summary TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS knowledge_concepts (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    concept_type VARCHAR(60) NOT NULL,
    description TEXT,
    synonyms TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS knowledge_chunks (
    id UUID PRIMARY KEY,
    document_id UUID NOT NULL REFERENCES knowledge_documents(id),
    title VARCHAR(500),
    content TEXT NOT NULL,
    keywords TEXT,
    evidence_level VARCHAR(30),
    population TEXT,
    context TEXT,
    limitations TEXT,
    citation TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS knowledge_evidence (
    id UUID PRIMARY KEY,
    chunk_id UUID NOT NULL REFERENCES knowledge_chunks(id),
    evidence_type VARCHAR(50) NOT NULL,
    evidence_level VARCHAR(30),
    confidence VARCHAR(30),
    population TEXT,
    context TEXT,
    outcome TEXT,
    limitations TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS knowledge_relationships (
    id UUID PRIMARY KEY,
    source_concept_id UUID NOT NULL REFERENCES knowledge_concepts(id),
    target_concept_id UUID NOT NULL REFERENCES knowledge_concepts(id),
    relationship_type VARCHAR(60) NOT NULL,
    strength NUMERIC(6,3),
    evidence_id UUID REFERENCES knowledge_evidence(id),
    notes TEXT,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(source_concept_id, target_concept_id, relationship_type)
);

CREATE TABLE IF NOT EXISTS knowledge_chunk_concepts (
    chunk_id UUID NOT NULL REFERENCES knowledge_chunks(id) ON DELETE CASCADE,
    concept_id UUID NOT NULL REFERENCES knowledge_concepts(id) ON DELETE CASCADE,
    PRIMARY KEY(chunk_id, concept_id)
);

CREATE TABLE IF NOT EXISTS knowledge_applicability (
    id UUID PRIMARY KEY,
    chunk_id UUID NOT NULL REFERENCES knowledge_chunks(id) ON DELETE CASCADE,
    population_type VARCHAR(60),
    age_min INTEGER,
    age_max INTEGER,
    goal VARCHAR(120),
    sport VARCHAR(120),
    condition VARCHAR(160),
    context VARCHAR(255),
    inclusion_rule TEXT,
    exclusion_rule TEXT,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS knowledge_restrictions (
    id UUID PRIMARY KEY,
    chunk_id UUID NOT NULL REFERENCES knowledge_chunks(id) ON DELETE CASCADE,
    restriction_type VARCHAR(60) NOT NULL,
    severity VARCHAR(30),
    condition VARCHAR(160),
    rule TEXT NOT NULL,
    referral_required BOOLEAN NOT NULL DEFAULT FALSE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_knowledge_sources_type ON knowledge_sources(source_type, active);
CREATE INDEX IF NOT EXISTS idx_knowledge_documents_source ON knowledge_documents(source_id, active);
CREATE INDEX IF NOT EXISTS idx_knowledge_chunks_document ON knowledge_chunks(document_id, active);
CREATE INDEX IF NOT EXISTS idx_knowledge_chunks_evidence ON knowledge_chunks(evidence_level, active);
CREATE INDEX IF NOT EXISTS idx_knowledge_concepts_type ON knowledge_concepts(concept_type, active);
CREATE INDEX IF NOT EXISTS idx_knowledge_applicability_filter ON knowledge_applicability(population_type, age_min, age_max, goal, sport, condition);
CREATE INDEX IF NOT EXISTS idx_knowledge_restrictions_chunk ON knowledge_restrictions(chunk_id, restriction_type);

INSERT INTO knowledge_sources (id,name,source_type,authors,publication_year,publisher,url,description)
VALUES
('10000000-0000-0000-0000-000000000001','ACSM Guidelines for Exercise Testing and Prescription','GUIDELINE','American College of Sports Medicine',2021,'Wolters Kluwer',NULL,'Fonte de referência para avaliação, teste e prescrição de exercício. Registrar apenas metadados e conhecimento licenciado/permitido.'),
('10000000-0000-0000-0000-000000000002','WHO Guidelines on Physical Activity and Sedentary Behaviour','GUIDELINE','World Health Organization',2020,'World Health Organization','https://www.who.int/publications/i/item/9789240015128','Diretriz institucional sobre atividade física e comportamento sedentário.'),
('10000000-0000-0000-0000-000000000003','ACSM Position Stands and Consensus Statements','POSITION_STAND','American College of Sports Medicine',NULL,'American College of Sports Medicine',NULL,'Coleção de posicionamentos e consensos para exercício, treinamento e populações específicas.')
ON CONFLICT (id) DO NOTHING;

INSERT INTO knowledge_documents (id,source_id,title,document_type,language,summary)
VALUES
('20000000-0000-0000-0000-000000000001','10000000-0000-0000-0000-000000000001','ACSM Guidelines — fonte de referência','GUIDELINE','pt-BR','Metadados da fonte para rastreabilidade do Knowledge Engine. Conteúdo integral não é armazenado.'),
('20000000-0000-0000-0000-000000000002','10000000-0000-0000-0000-000000000002','WHO Physical Activity Guidelines — fonte de referência','GUIDELINE','pt-BR','Metadados da fonte para rastreabilidade do Knowledge Engine. Conteúdo integral não é armazenado.'),
('20000000-0000-0000-0000-000000000003','10000000-0000-0000-0000-000000000003','ACSM Position Stands — coleção de referência','POSITION_STAND','pt-BR','Metadados da coleção para rastreabilidade. Cada evidência deverá ser adicionada com referência e permissão adequadas.')
ON CONFLICT (id) DO NOTHING;

INSERT INTO knowledge_concepts (id,name,concept_type,description,synonyms)
VALUES
('30000000-0000-0000-0000-000000000001','Treinamento de força','TRAINING','Treinamento voltado ao desenvolvimento de força e capacidades relacionadas.','musculação, treinamento resistido'),
('30000000-0000-0000-0000-000000000002','Avaliação física','ASSESSMENT','Processo estruturado de coleta e interpretação de indicadores físicos.','avaliação, assessment'),
('30000000-0000-0000-0000-000000000003','Atividade física','ACTIVITY','Movimento corporal relacionado à atividade física e exercício.','exercício físico'),
('30000000-0000-0000-0000-000000000004','Adulto','POPULATION','População adulta.','adultos'),
('30000000-0000-0000-0000-000000000005','Pessoa idosa','POPULATION','População de pessoas idosas.','idosos, older adults'),
('30000000-0000-0000-0000-000000000006','Diabetes tipo 2','CONDITION','Condição metabólica relevante para o contexto de exercício e atividade física.','DM2'),
('30000000-0000-0000-0000-000000000007','Hipertensão','CONDITION','Condição cardiovascular relevante para o contexto de exercício e atividade física.','pressão arterial elevada')
ON CONFLICT (id) DO NOTHING;

INSERT INTO knowledge_relationships (id,source_concept_id,target_concept_id,relationship_type,strength,notes)
VALUES
('40000000-0000-0000-0000-000000000001','30000000-0000-0000-0000-000000000001','30000000-0000-0000-0000-000000000002','CAN_INFORM',0.700,'Treinamento e avaliação devem permanecer relacionados, sem inferir prescrição automática.'),
('40000000-0000-0000-0000-000000000002','30000000-0000-0000-0000-000000000006','30000000-0000-0000-0000-000000000002','REQUIRES_CONTEXT',0.900,'Condições exigem contexto e evidência específica na recuperação de conhecimento.'),
('40000000-0000-0000-0000-000000000003','30000000-0000-0000-0000-000000000007','30000000-0000-0000-0000-000000000002','REQUIRES_CONTEXT',0.900,'Condições exigem contexto e evidência específica na recuperação de conhecimento.')
ON CONFLICT DO NOTHING;

INSERT INTO knowledge_chunks (id,document_id,title,content,keywords,evidence_level,population,context,limitations,citation)
VALUES
('50000000-0000-0000-0000-000000000001','20000000-0000-0000-0000-000000000001','Fonte base — avaliação e prescrição','Fonte de referência para avaliação, teste e prescrição de exercício. Consultar a publicação/licença apropriada antes de incorporar conteúdo derivado.','avaliação,prescrição,exercício,teste','REFERENCE','adultos','avaliação e prescrição','Metadado inicial; não substitui consulta à fonte original.','ACSM Guidelines for Exercise Testing and Prescription'),
('50000000-0000-0000-0000-000000000002','20000000-0000-0000-0000-000000000002','Fonte base — atividade física','Fonte institucional de referência para atividade física e comportamento sedentário em diferentes populações.','atividade física,sedentarismo,população,idade','REFERENCE','diversas populações','atividade física','Metadado inicial; não substitui consulta à diretriz original.','WHO Guidelines on Physical Activity and Sedentary Behaviour'),
('50000000-0000-0000-0000-000000000003','20000000-0000-0000-0000-000000000003','Fonte base — posicionamentos ACSM','Coleção de fontes de posicionamento e consenso para contextualizar recomendações de exercício.','consenso,position stand,exercício,treinamento','REFERENCE','diversas populações','exercício e treinamento','Metadado inicial; cada afirmação futura deverá apontar para sua fonte específica.','ACSM Position Stands and Consensus Statements')
ON CONFLICT (id) DO NOTHING;

INSERT INTO knowledge_chunk_concepts (chunk_id,concept_id)
VALUES
('50000000-0000-0000-0000-000000000001','30000000-0000-0000-0000-000000000002'),
('50000000-0000-0000-0000-000000000001','30000000-0000-0000-0000-000000000003'),
('50000000-0000-0000-0000-000000000002','30000000-0000-0000-0000-000000000003'),
('50000000-0000-0000-0000-000000000002','30000000-0000-0000-0000-000000000004'),
('50000000-0000-0000-0000-000000000002','30000000-0000-0000-0000-000000000005')
ON CONFLICT DO NOTHING;

INSERT INTO knowledge_applicability (id,chunk_id,population_type,goal,context,inclusion_rule)
VALUES
('60000000-0000-0000-0000-000000000001','50000000-0000-0000-0000-000000000001','ADULT','GENERAL','exercise testing and prescription','Use as a source locator; verify the original reference for specific decisions.'),
('60000000-0000-0000-0000-000000000002','50000000-0000-0000-0000-000000000002','MULTI_POPULATION','GENERAL','physical activity','Use as a source locator; filter by the student population before reasoning.'),
('60000000-0000-0000-0000-000000000003','50000000-0000-0000-0000-000000000003','MULTI_POPULATION','GENERAL','exercise','Use as a source locator and require a specific source for a concrete recommendation.')
ON CONFLICT (id) DO NOTHING;