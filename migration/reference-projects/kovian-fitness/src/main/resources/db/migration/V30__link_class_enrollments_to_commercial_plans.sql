ALTER TABLE class_enrollments
    ADD COLUMN plan_id VARCHAR(36);

ALTER TABLE class_enrollments
    ADD CONSTRAINT fk_class_enrollment_plan
    FOREIGN KEY (plan_id) REFERENCES commercial_plans (id);

CREATE INDEX idx_class_enrollment_plan ON class_enrollments (plan_id);
