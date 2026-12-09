CREATE TABLE IF NOT EXISTS nutrition_preferences (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL UNIQUE REFERENCES client_profiles(id) ON DELETE CASCADE,
    dietary_pattern VARCHAR(80),
    restrictions TEXT,
    allergies TEXT,
    disliked_foods TEXT,
    preferred_foods TEXT,
    cooking_level VARCHAR(40),
    budget_level VARCHAR(40),
    meals_per_day INTEGER,
    notes TEXT,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_nutrition_preferences_client ON nutrition_preferences(client_id);

CREATE TABLE IF NOT EXISTS nutrition_plan_feedback (
    id VARCHAR(36) PRIMARY KEY,
    meal_plan_id VARCHAR(36) NOT NULL REFERENCES meal_plans(id) ON DELETE CASCADE,
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
    adherence_percent NUMERIC(5,2),
    appetite_score INTEGER,
    energy_score INTEGER,
    difficulty_score INTEGER,
    comment TEXT,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_nutrition_feedback_client_date ON nutrition_plan_feedback(client_id, created_date DESC);

CREATE TABLE IF NOT EXISTS nutrition_shopping_lists (
    id VARCHAR(36) PRIMARY KEY,
    client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id) ON DELETE CASCADE,
    meal_plan_id VARCHAR(36) NOT NULL REFERENCES meal_plans(id) ON DELETE CASCADE,
    generated_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_nutrition_shopping_plan UNIQUE (client_id, meal_plan_id)
);

CREATE TABLE IF NOT EXISTS nutrition_shopping_items (
    id VARCHAR(36) PRIMARY KEY,
    shopping_list_id VARCHAR(36) NOT NULL REFERENCES nutrition_shopping_lists(id) ON DELETE CASCADE,
    food_id VARCHAR(36) NOT NULL REFERENCES foods(id),
    servings NUMERIC(10,2) NOT NULL,
    serving_size NUMERIC(10,2),
    serving_unit VARCHAR(30),
    checked BOOLEAN NOT NULL DEFAULT FALSE,
    created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_nutrition_shopping_food UNIQUE (shopping_list_id, food_id)
);
CREATE INDEX IF NOT EXISTS idx_nutrition_shopping_items_list ON nutrition_shopping_items(shopping_list_id);
