ALTER TABLE professional_copilot_interactions
    ADD COLUMN IF NOT EXISTS last_modified_date TIMESTAMP;

ALTER TABLE professional_copilot_interactions
    ADD COLUMN IF NOT EXISTS created_by VARCHAR(255);

UPDATE professional_copilot_interactions
SET created_by = 'system'
WHERE created_by IS NULL;

ALTER TABLE professional_copilot_interactions
    ALTER COLUMN created_by SET DEFAULT 'system';

ALTER TABLE professional_copilot_interactions
    ALTER COLUMN created_by SET NOT NULL;

ALTER TABLE professional_copilot_interactions
    ADD COLUMN IF NOT EXISTS last_modified_by VARCHAR(255);

CREATE INDEX IF NOT EXISTS idx_copilot_last_modified
    ON professional_copilot_interactions(last_modified_date);
