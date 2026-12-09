-- KOVI action federation query paths
CREATE INDEX IF NOT EXISTS idx_client_workout_plans_client_plan
  ON client_workout_plans(client_id, workout_plan_id);

CREATE INDEX IF NOT EXISTS idx_workout_plan_exercises_plan_position
  ON workout_plan_exercises(workout_plan_id, order_index);

CREATE INDEX IF NOT EXISTS idx_meal_plans_client_date
  ON meal_plans(client_id, plan_date DESC);

CREATE INDEX IF NOT EXISTS idx_ai_action_registry_client_status_date
  ON ai_action_registry(client_id, status, created_date DESC);

CREATE INDEX IF NOT EXISTS idx_exercises_active_name
  ON exercises(active, name);

CREATE INDEX IF NOT EXISTS idx_foods_active_name
  ON foods(active, name);

CREATE INDEX IF NOT EXISTS idx_ai_action_registry_preview_lookup
  ON ai_action_registry(recommendation_review_id, action_type, status);
