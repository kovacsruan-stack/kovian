CREATE TABLE IF NOT EXISTS forms (
 id VARCHAR(36) PRIMARY KEY,
 business_unit_id VARCHAR(36) NOT NULL REFERENCES business_units(id),
 owner_user_id VARCHAR(36) NOT NULL REFERENCES users(id),
 title VARCHAR(180) NOT NULL,
 description VARCHAR(1000),
 status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
 schema_json TEXT NOT NULL,
 version INTEGER NOT NULL DEFAULT 1,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS form_assignments (
 id VARCHAR(36) PRIMARY KEY,
 form_id VARCHAR(36) NOT NULL REFERENCES forms(id) ON DELETE CASCADE,
 client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
 due_date DATE,
 status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
 assigned_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 completed_date TIMESTAMP
);

CREATE TABLE IF NOT EXISTS form_submissions (
 id VARCHAR(36) PRIMARY KEY,
 form_id VARCHAR(36) NOT NULL REFERENCES forms(id),
 assignment_id VARCHAR(36) REFERENCES form_assignments(id),
 client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
 answers_json TEXT NOT NULL,
 submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 score NUMERIC(10,2)
);

CREATE INDEX IF NOT EXISTS idx_forms_business_unit_status ON forms(business_unit_id,status,updated_date DESC);
CREATE INDEX IF NOT EXISTS idx_forms_owner ON forms(owner_user_id,updated_date DESC);
CREATE INDEX IF NOT EXISTS idx_form_assignments_client ON form_assignments(client_id,status,due_date);
CREATE INDEX IF NOT EXISTS idx_form_assignments_form ON form_assignments(form_id,status);
CREATE INDEX IF NOT EXISTS idx_form_submissions_client ON form_submissions(client_id,submitted_at DESC);
CREATE UNIQUE INDEX IF NOT EXISTS uq_form_pending_assignment ON form_assignments(form_id,client_id) WHERE status IN ('PENDING','IN_PROGRESS');
