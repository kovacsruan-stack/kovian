ALTER TABLE professional_student_operational_recommendations
 ADD COLUMN IF NOT EXISTS signal_fingerprint VARCHAR(120),
 ADD COLUMN IF NOT EXISTS score_delta INTEGER,
 ADD COLUMN IF NOT EXISTS previous_score INTEGER,
 ADD COLUMN IF NOT EXISTS decision_by VARCHAR(36),
 ADD COLUMN IF NOT EXISTS decision_date TIMESTAMP;

UPDATE professional_student_operational_recommendations
SET signal_fingerprint = COALESCE(signal_fingerprint, md5(COALESCE(signals_json,'')))
WHERE signal_fingerprint IS NULL;

ALTER TABLE professional_student_operational_recommendations
 ALTER COLUMN signal_fingerprint SET NOT NULL;

CREATE INDEX IF NOT EXISTS idx_operational_rec_fingerprint_date
 ON professional_student_operational_recommendations(signal_fingerprint, generated_date DESC);
CREATE INDEX IF NOT EXISTS idx_operational_rec_feedback_date
 ON professional_student_operational_recommendations(professional_feedback, generated_date DESC);
CREATE INDEX IF NOT EXISTS idx_operational_rec_decision_date
 ON professional_student_operational_recommendations(decision_date DESC);
