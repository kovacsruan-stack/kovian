import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";

const read = (relativePath) => readFileSync(fileURLToPath(new URL(relativePath, import.meta.url)), "utf8");

test("V40 stores meal plans and fortnightly check-ins with tenant RLS", () => {
  const migration = read("../apps/api/src/main/resources/db/migration/V40__nutrition_meal_plans_and_fortnightly_checkins.sql");
  assert.match(migration, /meal_plan_json JSONB NOT NULL DEFAULT '\[\]'::jsonb/);
  assert.match(migration, /CREATE TABLE IF NOT EXISTS public\.trainer_wellness_checkins/);
  assert.match(migration, /UNIQUE \(tenant_id, customer_id, checked_at\)/);
  assert.match(migration, /ENABLE ROW LEVEL SECURITY/);
  assert.match(migration, /FORCE ROW LEVEL SECURITY/);
  assert.match(migration, /tenant_isolation_trainer_wellness_checkins/);
});

test("trainer API validates and persists check-ins and bounded meal-plan JSON", () => {
  const controller = read("../apps/api/src/main/java/com/kovian/api/trainer/TrainerModuleController.java");
  assert.match(controller, /@GetMapping\("\/checkins"\)/);
  assert.match(controller, /@PostMapping\("\/checkins"\)/);
  assert.match(controller, /normalizeMealPlanJson/);
  assert.match(controller, /node\.size\(\) > 40/);
  assert.match(controller, /TRAINER_WELLNESS_CHECKIN_CREATED/);
});

test("nutrition UI keeps approval gate and offers print-to-PDF after approval", () => {
  const panel = read("../src/components/NutritionModulePanel.tsx");
  const checkins = read("../src/components/FortnightlyCheckinsPanel.tsx");
  assert.match(panel, /plan\.nutritionistApproved/);
  assert.match(panel, /Gerar PDF/);
  assert.match(panel, /popup\.print\(\)/);
  assert.match(panel, /FortnightlyCheckinsPanel/);
  assert.match(checkins, /createTrainerWellnessCheckin/);
  assert.match(checkins, /listTrainerWellnessCheckins/);
});

test("V42 adds tenant-isolated nutrition profile, immutable plan versions and analysis history", () => {
  const migration = read("../apps/api/src/main/resources/db/migration/V42__nutrition_module_governance_and_versions.sql");
  assert.match(migration, /CREATE TABLE IF NOT EXISTS public\.trainer_nutrition_profiles/);
  assert.match(migration, /CREATE TABLE IF NOT EXISTS public\.trainer_nutrition_plan_versions/);
  assert.match(migration, /CREATE TABLE IF NOT EXISTS public\.trainer_nutrition_analyses/);
  assert.match(migration, /ALTER COLUMN target_kcal DROP NOT NULL/);
  assert.match(migration, /UNIQUE \(tenant_id, nutrition_plan_id, version_number\)/);
  assert.match(migration, /ENABLE ROW LEVEL SECURITY/);
  assert.match(migration, /FORCE ROW LEVEL SECURITY/);
  assert.match(migration, /snapshot_json JSONB NOT NULL/);
  assert.match(migration, /CREATE TRIGGER trg_trainer_nutrition_plan_versions_immutable/);
  assert.match(migration, /BEFORE UPDATE OR DELETE ON public\.trainer_nutrition_plan_versions/);
  assert.match(migration, /reject_trainer_nutrition_plan_version_mutation/);
  assert.match(migration, /pg_trigger_depth\(\) <= 1/);
  assert.match(migration, /REVOKE UPDATE, DELETE ON public\.trainer_nutrition_plan_versions FROM kovian_app/);
  assert.match(migration, /REVOKE UPDATE, DELETE ON public\.trainer_nutrition_plan_versions FROM kovian_runtime/);
  assert.match(migration, /REVOKE ALL PRIVILEGES ON TABLE public\.trainer_nutrition_plan_versions/);
  assert.match(migration, /GRANT SELECT, INSERT ON TABLE public\.trainer_nutrition_plan_versions/);
  assert.match(migration, /ALTER ROLE kovian_app NOINHERIT/);
  assert.match(migration, /GRANT kovian_runtime TO kovian_app WITH INHERIT FALSE/);
  assert.match(migration, /INSERT INTO public\.trainer_nutrition_plan_versions/);
});
