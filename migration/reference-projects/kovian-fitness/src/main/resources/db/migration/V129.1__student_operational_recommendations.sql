CREATE TABLE IF NOT EXISTS professional_student_operational_recommendations (
 id VARCHAR(36) PRIMARY KEY,
 client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
 score INTEGER NOT NULL,
 priority VARCHAR(20) NOT NULL,
 title VARCHAR(200) NOT NULL,
 explanation TEXT NOT NULL,
 signals_json TEXT NOT NULL,
 status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
 professional_feedback VARCHAR(40),
 feedback_note TEXT,
 acted_at TIMESTAMP,
 generated_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 last_modified_date TIMESTAMP,
 created_by VARCHAR(255) NOT NULL,
 last_modified_by VARCHAR(255)
);
CREATE INDEX IF NOT EXISTS idx_operational_rec_client_date ON professional_student_operational_recommendations(client_id, generated_date DESC);
CREATE INDEX IF NOT EXISTS idx_operational_rec_status_date ON professional_student_operational_recommendations(status, generated_date DESC);
CREATE INDEX IF NOT EXISTS idx_operational_rec_score ON professional_student_operational_recommendations(score DESC, generated_date DESC);
