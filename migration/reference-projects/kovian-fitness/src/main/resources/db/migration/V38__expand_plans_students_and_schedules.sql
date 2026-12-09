CREATE TABLE IF NOT EXISTS contract_templates
(
    id                 VARCHAR(36)  NOT NULL,
    name               VARCHAR(120) NOT NULL,
    content            TEXT         NOT NULL,
    version            VARCHAR(40)  NOT NULL,
    active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_date       TIMESTAMP    NOT NULL,
    last_modified_date TIMESTAMP,
    created_by         VARCHAR(255) NOT NULL,
    last_modified_by   VARCHAR(255),
    CONSTRAINT pk_contract_templates PRIMARY KEY (id)
);

CREATE INDEX IF NOT EXISTS idx_contract_template_active ON contract_templates (active);
CREATE INDEX IF NOT EXISTS idx_contract_template_name ON contract_templates (name);

ALTER TABLE commercial_plans ADD COLUMN IF NOT EXISTS contract_template_id VARCHAR(36);
ALTER TABLE commercial_plans ADD COLUMN IF NOT EXISTS replacement_enabled BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE commercial_plans ADD COLUMN IF NOT EXISTS replacement_credits INTEGER NOT NULL DEFAULT 0;
ALTER TABLE commercial_plans ADD COLUMN IF NOT EXISTS replacement_validity_days INTEGER NOT NULL DEFAULT 30;
ALTER TABLE commercial_plans ADD COLUMN IF NOT EXISTS cancellation_window_hours INTEGER NOT NULL DEFAULT 12;
ALTER TABLE commercial_plans ADD COLUMN IF NOT EXISTS sales_status VARCHAR(30) NOT NULL DEFAULT 'AVAILABLE';
ALTER TABLE commercial_plans ADD COLUMN IF NOT EXISTS modality VARCHAR(40);
ALTER TABLE commercial_plans ADD COLUMN IF NOT EXISTS market_region VARCHAR(20) NOT NULL DEFAULT 'BRAZIL';

CREATE INDEX IF NOT EXISTS idx_commercial_plan_template ON commercial_plans (contract_template_id);
CREATE INDEX IF NOT EXISTS idx_commercial_plan_sales_status ON commercial_plans (sales_status);
CREATE INDEX IF NOT EXISTS idx_commercial_plan_market_region ON commercial_plans (market_region);

DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_commercial_plan_contract_template') THEN
        ALTER TABLE commercial_plans
            ADD CONSTRAINT fk_commercial_plan_contract_template
            FOREIGN KEY (contract_template_id) REFERENCES contract_templates(id) ON DELETE SET NULL;
    END IF;
END $$;

ALTER TABLE training_classes ADD COLUMN IF NOT EXISTS schedule_days VARCHAR(120);
ALTER TABLE training_classes ADD COLUMN IF NOT EXISTS recurrence_interval_weeks INTEGER NOT NULL DEFAULT 1;
ALTER TABLE training_classes ADD COLUMN IF NOT EXISTS repeat_until DATE;

CREATE TABLE IF NOT EXISTS student_groups
(
    id                 VARCHAR(36)  NOT NULL,
    name               VARCHAR(100) NOT NULL,
    description        VARCHAR(255),
    active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_date       TIMESTAMP    NOT NULL,
    last_modified_date TIMESTAMP,
    created_by         VARCHAR(255) NOT NULL,
    last_modified_by   VARCHAR(255),
    CONSTRAINT pk_student_groups PRIMARY KEY (id),
    CONSTRAINT uk_student_groups_name UNIQUE (name)
);

CREATE INDEX IF NOT EXISTS idx_student_group_active ON student_groups (active);

ALTER TABLE client_profiles ADD COLUMN IF NOT EXISTS minor BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE client_profiles ADD COLUMN IF NOT EXISTS country_code VARCHAR(2);
ALTER TABLE client_profiles ADD COLUMN IF NOT EXISTS student_group_id VARCHAR(36);
ALTER TABLE client_profiles ADD COLUMN IF NOT EXISTS guardian_name VARCHAR(160);
ALTER TABLE client_profiles ADD COLUMN IF NOT EXISTS guardian_phone VARCHAR(30);
ALTER TABLE client_profiles ADD COLUMN IF NOT EXISTS guardian_birth_date DATE;

CREATE INDEX IF NOT EXISTS idx_client_country ON client_profiles (country_code);
CREATE INDEX IF NOT EXISTS idx_client_group ON client_profiles (student_group_id);

DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_client_student_group') THEN
        ALTER TABLE client_profiles
            ADD CONSTRAINT fk_client_student_group
            FOREIGN KEY (student_group_id) REFERENCES student_groups(id) ON DELETE SET NULL;
    END IF;
END $$;

INSERT INTO student_groups (id, name, description, active, created_date, created_by)
VALUES
('sg-personal-academia', 'Personal Academia', 'Alunos de acompanhamento individual em academia.', TRUE, NOW(), 'SYSTEM'),
('sg-funcional-adulto', 'Funcional Adulto', 'Turmas de funcional para adultos.', TRUE, NOW(), 'SYSTEM'),
('sg-funcional-kids', 'Funcional Kids', 'Turmas e acompanhamento funcional para crianças.', TRUE, NOW(), 'SYSTEM')
ON CONFLICT (name) DO NOTHING;
