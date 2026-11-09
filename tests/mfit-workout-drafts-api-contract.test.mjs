import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const migration = readFileSync(new URL("../apps/api/src/main/resources/db/migration/V29__mfit_workout_drafts_and_audit.sql", import.meta.url), "utf8");
const controller = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/trainer/MfitWorkoutDraftController.java", import.meta.url), "utf8");

test("MFIT workout drafts are tenant isolated and auditable", () => {
  assert.match(migration, /CREATE TABLE public\.mfit_workout_drafts/);
  assert.match(migration, /FOREIGN KEY \(tenant_id, customer_id\)/);
  assert.match(migration, /ALTER TABLE public\.mfit_workout_drafts ENABLE ROW LEVEL SECURITY/);
  assert.match(migration, /current_setting\('kovian\.tenant_id', true\)/);
  assert.match(migration, /CREATE TABLE public\.mfit_workout_audit_events/);
  assert.match(migration, /provider_confirmation_token_ciphertext BYTEA/);
});

test("draft API enforces membership roles, revision checks and preview invalidation", () => {
  assert.match(controller, /TenantTransactionExecutor/);
  assert.match(controller, /Set\.of\("OWNER", "ADMIN", "MANAGER", "STAFF"\)/);
  assert.match(controller, /expectedRevision/);
  assert.match(controller, /content_sha256 = NULL/);
  assert.match(controller, /authorized_by_membership_id = NULL/);
  assert.match(controller, /DRAFT_UPDATED_PREVIEW_INVALIDATED/);
});

test("provider preview endpoint fails closed until MFIT server authorization exists", () => {
  assert.match(controller, /@PostMapping\("\/drafts\/\{draftId\}\/preview"\)/);
  assert.match(controller, /HttpStatus\.SERVICE_UNAVAILABLE/);
  assert.match(controller, /No provider preview was executed/);
  assert.doesNotMatch(controller, /mfit_workouts\(/);
});
