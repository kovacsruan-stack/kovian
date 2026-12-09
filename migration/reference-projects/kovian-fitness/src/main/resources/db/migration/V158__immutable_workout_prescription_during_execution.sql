-- Block 61: immutable workout prescription while an execution is open.
CREATE OR REPLACE FUNCTION assert_workout_plan_not_in_open_execution(p_plan_id VARCHAR)
RETURNS VOID
LANGUAGE plpgsql
AS $$
BEGIN
    IF p_plan_id IS NULL THEN RETURN; END IF;
    IF EXISTS (
        SELECT 1
        FROM client_workout_plans cwp
        JOIN workout_execution_sessions wes ON wes.client_workout_plan_id = cwp.id
        WHERE cwp.workout_plan_id = p_plan_id
          AND wes.status IN ('ACTIVE', 'PAUSED')
    ) THEN
        RAISE EXCEPTION 'Workout prescription cannot be mutated while an execution is ACTIVE or PAUSED';
    END IF;
END;
$$;

CREATE OR REPLACE FUNCTION block_open_execution_plan_exercise_mutation()
RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE plan_id VARCHAR(36);
BEGIN
    plan_id := COALESCE(NEW.workout_plan_id, OLD.workout_plan_id);
    PERFORM assert_workout_plan_not_in_open_execution(plan_id);
    IF TG_OP = 'DELETE' THEN RETURN OLD; ELSE RETURN NEW; END IF;
END;
$$;

DROP TRIGGER IF EXISTS trg_block_open_execution_plan_exercise_mutation ON workout_plan_exercises;
CREATE TRIGGER trg_block_open_execution_plan_exercise_mutation
BEFORE INSERT OR UPDATE OR DELETE ON workout_plan_exercises
FOR EACH ROW EXECUTE FUNCTION block_open_execution_plan_exercise_mutation();

CREATE OR REPLACE FUNCTION block_open_execution_plan_node_mutation()
RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE plan_id VARCHAR(36);
BEGIN
    plan_id := COALESCE(NEW.workout_plan_id, OLD.workout_plan_id);
    PERFORM assert_workout_plan_not_in_open_execution(plan_id);
    IF TG_OP = 'DELETE' THEN RETURN OLD; ELSE RETURN NEW; END IF;
END;
$$;

DROP TRIGGER IF EXISTS trg_block_open_execution_plan_node_mutation ON workout_plan_nodes;
CREATE TRIGGER trg_block_open_execution_plan_node_mutation
BEFORE INSERT OR UPDATE OR DELETE ON workout_plan_nodes
FOR EACH ROW EXECUTE FUNCTION block_open_execution_plan_node_mutation();

CREATE OR REPLACE FUNCTION block_open_execution_progression_rule_mutation()
RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE plan_id VARCHAR(36);
BEGIN
    SELECT workout_plan_id INTO plan_id
    FROM workout_plan_exercises
    WHERE id = COALESCE(NEW.workout_plan_exercise_id, OLD.workout_plan_exercise_id);
    PERFORM assert_workout_plan_not_in_open_execution(plan_id);
    IF TG_OP = 'DELETE' THEN RETURN OLD; ELSE RETURN NEW; END IF;
END;
$$;

DROP TRIGGER IF EXISTS trg_block_open_execution_progression_rule_mutation ON workout_progression_rules;
CREATE TRIGGER trg_block_open_execution_progression_rule_mutation
BEFORE INSERT OR UPDATE OR DELETE ON workout_progression_rules
FOR EACH ROW EXECUTE FUNCTION block_open_execution_progression_rule_mutation();
