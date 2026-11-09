import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const read = path => readFileSync(new URL(`../${path}`, import.meta.url), "utf8");
const controller = read("apps/api/src/main/java/com/kovian/api/trainer/MfitWorkoutDraftController.java");
const service = read("apps/api/src/main/java/com/kovian/api/trainer/MfitWorkoutDraftService.java");
const migration = read("apps/api/src/main/resources/db/migration/V29__mfit_workout_drafts_tenant_rls.sql");
const ui = read("src/components/TrainerModulePanel.tsx");
const api = read("src/lib/api.ts");

test("MFIT draft endpoints expose only local create/read/update/validate operations", () => {
  assert.match(controller, /@PostMapping\("\/drafts"\)/);
  assert.match(controller, /@GetMapping\("\/drafts\/\{draftId\}"\)/);
  assert.match(controller, /@PatchMapping\("\/drafts\/\{draftId\}"\)/);
  assert.match(controller, /@PostMapping\("\/drafts\/\{draftId\}\/validate"\)/);
  assert.doesNotMatch(controller, /confirm|preview|authorize/i);
});

test("MFIT drafts enforce tenant membership, write roles, RLS and audit events", () => {
  assert.match(service, /executeForTenant\(authentication, tenantSlug/);
  assert.match(service, /Set\.of\("OWNER", "ADMIN", "MANAGER", "STAFF"\)/);
  assert.match(service, /appendAudit\(membership/);
  assert.match(migration, /ENABLE ROW LEVEL SECURITY/);
  assert.match(migration, /current_setting\('kovian\.tenant_id', true\)/);
  assert.match(migration, /FOREIGN KEY \(tenant_id, actor_membership_id\)/);
});

test("MFIT draft updates invalidate prior validation and preserve an immutable plan fingerprint", () => {
  assert.match(service, /state = 'DRAFT', updated_at = now\(\)/);
  assert.match(service, /plan_sha256 = \?/);
  assert.match(service, /MessageDigest\.getInstance\("SHA-256"\)/);
  assert.match(service, /state IN \('DRAFT', 'VALIDATED', 'NEEDS_CLARIFICATION'\)/);
});

test("Trainer UI labels provider preview and confirmation as unavailable until homologation", () => {
  assert.match(ui, /Salvar rascunho/);
  assert.match(ui, /Validar ficha/);
  assert.match(ui, /prévia MFIT, autorização e confirmação externa permanecem bloqueadas/);
  assert.match(api, /createMfitWorkoutDraft/);
  assert.match(api, /validateMfitWorkoutDraft/);
});

test("Trainer workout builder supports multiple sessions, bi-set grouping and drop-set rows", () => {
  assert.match(ui, /sessions\.map\(session =>/);
  assert.match(ui, /combination_key/);
  assert.match(ui, /Drop-set: reduzir a carga/);
  assert.match(ui, /Adicionar sessão/);
  assert.match(ui, /sessions\.length >= 14/);
});
