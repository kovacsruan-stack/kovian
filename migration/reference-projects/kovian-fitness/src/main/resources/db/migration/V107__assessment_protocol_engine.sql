CREATE TABLE IF NOT EXISTS assessment_protocols (
 id VARCHAR(36) PRIMARY KEY,
 business_unit_id VARCHAR(36) NOT NULL REFERENCES business_units(id),
 name VARCHAR(180) NOT NULL,
 assessment_type VARCHAR(60) NOT NULL,
 objective VARCHAR(500),
 population VARCHAR(120),
 protocol TEXT,
 equipment TEXT,
 execution TEXT,
 interpretation TEXT,
 normative_reference TEXT,
 contraindications TEXT,
 evidence_notes TEXT,
 active BOOLEAN NOT NULL DEFAULT TRUE,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS assessment_tests (
 id VARCHAR(36) PRIMARY KEY,
 protocol_id VARCHAR(36) NOT NULL REFERENCES assessment_protocols(id) ON DELETE CASCADE,
 name VARCHAR(180) NOT NULL,
 metric VARCHAR(120),
 unit VARCHAR(40),
 instructions TEXT,
 result_type VARCHAR(30) NOT NULL DEFAULT 'NUMBER',
 min_value NUMERIC(12,3),
 max_value NUMERIC(12,3),
 active BOOLEAN NOT NULL DEFAULT TRUE,
 sort_order INTEGER NOT NULL DEFAULT 0
);
CREATE TABLE IF NOT EXISTS assessment_results (
 id VARCHAR(36) PRIMARY KEY,
 client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
 protocol_id VARCHAR(36) NOT NULL REFERENCES assessment_protocols(id),
 test_id VARCHAR(36) NOT NULL REFERENCES assessment_tests(id),
 assessment_id VARCHAR(36) REFERENCES fitness_assessments(id),
 result_value NUMERIC(14,4),
 result_text TEXT,
 measured_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 interpretation TEXT,
 limitations TEXT,
 created_by VARCHAR(36) REFERENCES users(id)
);
CREATE INDEX IF NOT EXISTS idx_assessment_protocol_bu_type ON assessment_protocols(business_unit_id,assessment_type,active);
CREATE INDEX IF NOT EXISTS idx_assessment_tests_protocol ON assessment_tests(protocol_id,sort_order);
CREATE INDEX IF NOT EXISTS idx_assessment_results_client_date ON assessment_results(client_id,measured_at DESC);
CREATE INDEX IF NOT EXISTS idx_assessment_results_protocol_test ON assessment_results(protocol_id,test_id,measured_at DESC);
