CREATE TABLE trainer_tasks (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36),
    assigned_to_user_id VARCHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description TEXT,
    priority VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    source_type VARCHAR(40),
    source_key VARCHAR(180),
    due_at TIMESTAMP,
    snoozed_until TIMESTAMP,
    completed_at TIMESTAMP,
    created_date TIMESTAMP,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(100),
    last_modified_by VARCHAR(100),
    CONSTRAINT fk_trainer_task_client FOREIGN KEY (client_id) REFERENCES client_profiles(id)
);

CREATE INDEX idx_trainer_tasks_assignee_status_due ON trainer_tasks(assigned_to_user_id,status,due_at);
CREATE INDEX idx_trainer_tasks_client_status ON trainer_tasks(client_id,status);
CREATE UNIQUE INDEX uk_trainer_tasks_source_key ON trainer_tasks(assigned_to_user_id,source_key) WHERE source_key IS NOT NULL;