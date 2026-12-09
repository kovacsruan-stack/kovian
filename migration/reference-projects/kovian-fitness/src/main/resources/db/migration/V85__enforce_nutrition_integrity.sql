-- Nutrition domain integrity and reporting indexes.
DO $$
BEGIN
 IF EXISTS(SELECT 1 FROM meal_plans WHERE target_calories IS NOT NULL AND target_calories<=0) THEN RAISE EXCEPTION 'Invalid nutrition target calories'; END IF;
 IF EXISTS(SELECT 1 FROM meal_plans WHERE total_calories IS NOT NULL AND total_calories<0) THEN RAISE EXCEPTION 'Invalid nutrition total calories'; END IF;
 IF EXISTS(SELECT 1 FROM meals WHERE calories IS NOT NULL AND calories<0) THEN RAISE EXCEPTION 'Invalid meal calories'; END IF;
 IF EXISTS(SELECT 1 FROM meal_foods WHERE servings<=0) THEN RAISE EXCEPTION 'Invalid meal food servings'; END IF;
 IF EXISTS(SELECT 1 FROM water_intake WHERE amount_ml<=0) THEN RAISE EXCEPTION 'Invalid water amount'; END IF;
 IF EXISTS(SELECT 1 FROM water_intake WHERE target_ml IS NOT NULL AND target_ml<=0) THEN RAISE EXCEPTION 'Invalid water target'; END IF;
END $$;

ALTER TABLE meal_plans ADD CONSTRAINT ck_meal_plan_target_calories_positive CHECK (target_calories IS NULL OR target_calories>0) NOT VALID;
ALTER TABLE meal_plans VALIDATE CONSTRAINT ck_meal_plan_target_calories_positive;
ALTER TABLE meal_plans ADD CONSTRAINT ck_meal_plan_total_calories_nonnegative CHECK (total_calories IS NULL OR total_calories>=0) NOT VALID;
ALTER TABLE meal_plans VALIDATE CONSTRAINT ck_meal_plan_total_calories_nonnegative;
ALTER TABLE meals ADD CONSTRAINT ck_meal_calories_nonnegative CHECK (calories IS NULL OR calories>=0) NOT VALID;
ALTER TABLE meals VALIDATE CONSTRAINT ck_meal_calories_nonnegative;
ALTER TABLE meal_foods ADD CONSTRAINT ck_meal_food_servings_positive CHECK (servings>0) NOT VALID;
ALTER TABLE meal_foods VALIDATE CONSTRAINT ck_meal_food_servings_positive;
ALTER TABLE water_intake ADD CONSTRAINT ck_water_amount_positive CHECK (amount_ml>0) NOT VALID;
ALTER TABLE water_intake VALIDATE CONSTRAINT ck_water_amount_positive;
ALTER TABLE water_intake ADD CONSTRAINT ck_water_target_positive CHECK (target_ml IS NULL OR target_ml>0) NOT VALID;
ALTER TABLE water_intake VALIDATE CONSTRAINT ck_water_target_positive;

CREATE INDEX IF NOT EXISTS idx_meals_plan_completed ON meals(meal_plan_id,completed);
CREATE INDEX IF NOT EXISTS idx_meal_plans_client_date_id ON meal_plans(client_id,plan_date DESC,id DESC);
CREATE INDEX IF NOT EXISTS idx_water_client_date_id ON water_intake(client_id,intake_date DESC,id DESC);
