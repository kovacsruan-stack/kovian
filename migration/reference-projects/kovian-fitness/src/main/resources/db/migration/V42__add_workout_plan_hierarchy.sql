CREATE TABLE IF NOT EXISTS workout_plan_nodes (
    id VARCHAR(36) PRIMARY KEY,
    workout_plan_id VARCHAR(36) NOT NULL,
    parent_id VARCHAR(36),
    node_type VARCHAR(20) NOT NULL,
    name VARCHAR(160) NOT NULL,
    description TEXT,
    order_index INTEGER NOT NULL,
    week_number INTEGER,
    session_number INTEGER,
    created_date TIMESTAMP NOT NULL,
    last_modified_date TIMESTAMP,
    created_by VARCHAR(36) NOT NULL,
    last_modified_by VARCHAR(36),
    CONSTRAINT fk_wpn_plan FOREIGN KEY (workout_plan_id) REFERENCES workout_plans(id),
    CONSTRAINT fk_wpn_parent FOREIGN KEY (parent_id) REFERENCES workout_plan_nodes(id),
    CONSTRAINT ck_wpn_type CHECK (node_type IN ('MESOCYCLE','WEEK','SESSION')),
    CONSTRAINT ck_wpn_order_non_negative CHECK (order_index >= 0),
    CONSTRAINT ck_wpn_week_positive CHECK (week_number IS NULL OR week_number > 0),
    CONSTRAINT ck_wpn_session_positive CHECK (session_number IS NULL OR session_number > 0)
);

CREATE INDEX IF NOT EXISTS idx_wpn_plan_type_order ON workout_plan_nodes(workout_plan_id, node_type, order_index);
CREATE INDEX IF NOT EXISTS idx_wpn_parent_order ON workout_plan_nodes(parent_id, order_index);
CREATE UNIQUE INDEX IF NOT EXISTS uq_wpn_root_order ON workout_plan_nodes(workout_plan_id, order_index) WHERE parent_id IS NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_wpn_child_order ON workout_plan_nodes(workout_plan_id, parent_id, order_index) WHERE parent_id IS NOT NULL;

ALTER TABLE workout_plan_exercises ADD COLUMN IF NOT EXISTS structure_node_id VARCHAR(36);
ALTER TABLE workout_plan_exercises ADD CONSTRAINT fk_wpe_structure_node FOREIGN KEY (structure_node_id) REFERENCES workout_plan_nodes(id);
CREATE INDEX IF NOT EXISTS idx_wpe_structure_node ON workout_plan_exercises(structure_node_id);
