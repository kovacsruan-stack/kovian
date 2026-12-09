import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const authGate = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
const styles = readFileSync(new URL("../src/styles.css", import.meta.url), "utf8");
const panel = readFileSync(new URL("../src/components/TrainerModulePanel.tsx", import.meta.url), "utf8");
const api = readFileSync(new URL("../src/lib/api.ts", import.meta.url), "utf8");
const registry = readFileSync(new URL("../registry/integrations.yaml", import.meta.url), "utf8");
const mfitContract = JSON.parse(readFileSync(new URL("../contracts/mfit-mcp-capability-catalog-v1.json", import.meta.url), "utf8"));
const trainerContract = JSON.parse(readFileSync(new URL("../contracts/trainer-ruan-module-v1.json", import.meta.url), "utf8"));
const productManifest = JSON.parse(readFileSync(new URL("../products/kovian/manifest.json", import.meta.url), "utf8"));
const moduleRegistry = readFileSync(new URL("../registry/modules.yaml", import.meta.url), "utf8");
const migrationV29 = readFileSync(new URL("../apps/api/src/main/resources/db/migration/V29__trainer_ruan_native_domain_and_hybrid_ai.sql", import.meta.url), "utf8");
const aiRouter = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/trainer/HybridAiRouterService.java", import.meta.url), "utf8");
const mfitAdapter = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/trainer/MfitIntegrationAdapterService.java", import.meta.url), "utf8");
const trainerController = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/trainer/TrainerModuleController.java", import.meta.url), "utf8");

test("Treinador Ruan is exposed as a native authenticated workspace area", () => {
  assert.match(authGate, /"trainer"/);
  assert.match(authGate, /TrainerModulePanel/);
  assert.match(authGate, /Treinador/);
  assert.ok(styles.includes('.live-content[data-active-area="trainer"] [data-module]:not([data-module="trainer"])'));
});

test("MFIT panel does not claim a live connection or execute external writes", () => {
  assert.match(panel, /runtime a homologar/);
  assert.match(panel, /especialistas em revisão/);
  assert.match(api, /agentCatalogStatus: "DRAFT_PR"/);
  assert.match(panel, /MFIT não conectado/);
  assert.match(panel, /não compartilha automaticamente credenciais/);
  assert.match(panel, /Nenhuma consulta ou alteração externa é executada/);
  assert.match(api, /getTrainerModuleOverview/);
  assert.match(api, /DOCUMENTED_NOT_CONNECTED/);
  assert.match(api, /requiresIdempotency/);
  assert.match(api, /requiresReconciliation/);
  assert.match(panel, /Reconciliação antes de repetir/);
});

test("MFIT is registered through the governed KOVIAN integration boundary", () => {
  assert.ok(registry.includes("id: mfit-personal, producer: mfit-personal, consumer: kovian, mode: mcp-adapter"));
  assert.equal(mfitContract.id, "mfit-mcp-capability-catalog-v1");
  assert.equal(mfitContract.capabilities.length, 18);
  assert.ok(mfitContract.capabilities.includes("clients.profile.change.preview"));
  assert.ok(mfitContract.capabilities.includes("groups.mutation.preview"));
  assert.equal(mfitContract.status, "discovered-not-connected");
  assert.equal(mfitContract.chatConnector.status, "available-in-current-assistant-session");
  assert.equal(mfitContract.chatConnector.tools.length, 8);
  assert.equal(mfitContract.backendAdapter.status, "not-connected");
  assert.equal(mfitContract.authorization.chatgptSessionReusableByBackend, false);
  assert.equal(mfitContract.schemaStatus, "unverified");
  assert.equal(mfitContract.integrationBoundary.tenantIsolationRequired, true);
  assert.equal(mfitContract.constraints.writesRequirePreviewAndHumanApproval, true);
  assert.equal(mfitContract.integrationBoundary.domainConsumer, "kovian.training");
});

test("Treinador Ruan is an internal module of the single KOVIAN product", () => {
  assert.equal(trainerContract.id, "trainer-ruan-module-v1");
  assert.equal(trainerContract.hostProduct, "kovian");
  assert.equal(trainerContract.domainOwner, "kovian.training");
  assert.equal(trainerContract.reasoningOwner, "kovian.kovi-ai");
  assert.match(authGate, /TrainerModulePanel/);
  assert.match(panel, /fitnessFederation/);
  assert.match(api, /fitness.get_student_context/);
  assert.equal(trainerContract.authorization.aiDirectDatabaseAccess, false);
  assert.equal(trainerContract.authorization.federationIdentityMappingRequired, false);
  assert.equal(trainerContract.authorization.identityMappingStatus, "shared-canonical-tenant-and-user-identities");
  assert.ok(productManifest.modules.includes("trainer-ruan"));
  assert.equal(productManifest.architecture.applicationTopology, "single-user-windows-desktop");
  assert.equal(productManifest.architecture.database, "local-canonical-database-postgresql-compatibility-phase");
  assert.equal(productManifest.architecture.databaseMigrationTarget, "evaluate-sqlite-after-data-access-audit");
  assert.equal(productManifest.architecture.separateFitnessFinanceTrainerProducts, undefined);
  assert.ok(productManifest.modules.includes("training"));
  assert.ok(productManifest.modules.includes("personal-finance"));
  assert.ok(productManifest.optionalVerticalModules.some(module => module.id === "trainer-ruan" && module.featureFlag === "trainer-ruan-enabled" && module.requiredCapabilities.includes("trainer-ruan-intelligence")));
  assert.match(moduleRegistry, /id: trainer-ruan, version: "0.1.0", owner: kovian, domainOwner: kovian.training, scope: internal/);
  assert.doesNotMatch(moduleRegistry, /owner: kovian-(fitness|finance)/);
});

test("V29 migration establishes RLS-protected tables for students, workouts, sessions, assessments, MFIT previews, and AI routing", () => {
  for (const tbl of [
    "trainer_student_profiles",
    "trainer_workout_plans",
    "trainer_session_logs",
    "trainer_physical_assessments",
    "trainer_mfit_sync_operations",
    "trainer_ai_routing_ledger",
  ]) {
    assert.ok(migrationV29.includes(`CREATE TABLE ${tbl}`), tbl);
  }
  assert.match(migrationV29, /chk_trainer_workout_active_requires_confirmation/);
  assert.match(migrationV29, /ENABLE ROW LEVEL SECURITY/);
  assert.match(migrationV29, /kovian_tenant_isolation/);
});

test("Hybrid AI router and MFIT adapter enforce PII redaction, medical scope boundaries, and mandatory human confirmation", () => {
  assert.match(aiRouter, /MEDICAL_SCOPE_DISCLAIMER/);
  assert.match(aiRouter, /redactPii/);
  assert.match(aiRouter, /containsMedicalDiagnosisRequest/);
  assert.match(aiRouter, /ONLINE_GEMINI|LOCAL_RUNTIME|GOVERNED_DETERMINISTIC/);
  assert.match(mfitAdapter, /PREVIEWED/);
  assert.match(mfitAdapter, /APPROVED_PENDING_TRANSPORT/);
  assert.match(mfitAdapter, /FOR UPDATE/);
  assert.match(trainerController, /@TenantScoped/);
  assert.match(trainerController, /@PostMapping\("\/workouts\/\{workoutId\}\/confirm"\)/);
  assert.match(trainerController, /@PostMapping\("\/mfit\/preview"\)/);
  assert.match(trainerController, /@PostMapping\("\/mfit\/operations\/\{operationId\}\/confirm"\)/);
});

test("V30 migration and Private Hybrid V2 endpoints enforce Smart Nutrition CRN approval, exercise catalog, prompt-injection defense, and managerial finance", () => {
  const migrationV30 = readFileSync(new URL("../apps/api/src/main/resources/db/migration/V30__trainer_evolution_nutrition_and_hybrid_outbox.sql", import.meta.url), "utf8");
  const financeController = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/finance/EnterpriseFinanceController.java", import.meta.url), "utf8");

  for (const tbl of ["trainer_exercise_catalog", "trainer_nutrition_plans", "hybrid_client_sync_ledger"]) {
    assert.ok(migrationV30.includes(`CREATE TABLE ${tbl}`), tbl);
  }
  assert.match(migrationV29, /NUTRITION_ORGANIZATION/);
  assert.match(migrationV30, /chk_nutrition_plan_approved_requires_nutritionist/);
  assert.match(migrationV30, /nutritionist_crn ~ '\^CRN-\[0-9\]\{1,2\}\[ \/A-Z0-9-\]\{2,20\}\$'/);
  assert.match(migrationV30, /sequence_number/);
  assert.match(migrationV30, /DEAD_LETTER/);
  assert.match(migrationV30, /ENABLE ROW LEVEL SECURITY/);
  assert.match(migrationV30, /kovian_tenant_isolation/);

  assert.match(aiRouter, /NUTRITION_CLINICAL_DISCLAIMER/);
  assert.match(aiRouter, /containsPromptInjectionAttempt/);
  assert.match(aiRouter, /calculateNutritionalTargets/);
  assert.match(trainerController, /@GetMapping\("\/exercises"\)/);
  assert.match(trainerController, /@PostMapping\("\/nutrition\/calculate"\)/);
  assert.match(trainerController, /@PostMapping\("\/nutrition\/plans\/\{planId\}\/approve"\)/);
  assert.match(trainerController, /\^CRN-\[0-9\]\{1,2\}\[ \/A-Z0-9-\]\{2,20\}\$/);
  assert.match(trainerController, /@PostMapping\("\/sync\/batch"\)/);
  assert.match(trainerController, /@GetMapping\("\/sync\/ledger"\)/);
  assert.match(trainerController, /@PostMapping\("\/sync\/dead-letter\/\{idempotencyKey\}\/reprocess"\)/);
  assert.match(trainerController, /@GetMapping\("\/mfit\/reconciliation"\)/);
  assert.match(trainerController, /@PostMapping\("\/mfit\/operations\/\{operationId\}\/reconcile"\)/);
  assert.match(mfitAdapter, /MFIT_ORIGIN/);
  assert.match(mfitAdapter, /KOVIAN_ORIGIN/);
  assert.match(mfitAdapter, /SYNCHRONIZED/);
  assert.match(mfitAdapter, /CONFLICT_DETECTED/);
  assert.match(mfitAdapter, /REJECTED/);
  assert.match(financeController, /@GetMapping\("\/reports\/managerial-summary"\)/);
  assert.match(financeController, /FROM finance_document_settlements/);
  assert.match(financeController, /j\.status IN \('POSTED', 'REVERSED'\)/);
  assert.match(panel, /Nutrição Inteligente/);
  assert.match(panel, /Biblioteca de Exercícios/);
  assert.match(trainerController, /parsedResourceId = UUID\.fromString\(resourceId\.trim\(\)\)/);
  assert.match(trainerController, /VALUES \(\?, \?, \?, 'TRAINER_RUAN', \?, CAST\(\? AS jsonb\)\)/);
});

test("Workout composer creates a real KOVIAN draft and prepares MFIT preview from its saved prescriptions", () => {
  assert.match(panel, /data-module-section="workout-composer"/);
  assert.match(panel, /createTrainerWorkoutPlan/);
  assert.match(panel, /confirmImmediately: false/);
  assert.match(panel, /workoutExercises\.map/);
  assert.match(panel, /handleCreateWorkoutMfitPreview/);
  assert.match(panel, /source: "KOVIAN_TRAINER_WORKOUT"/);
  assert.match(panel, /providerPreviewExecuted: false/);
  assert.match(panel, /Preparar prévia MFIT/);
  assert.match(panel, /Confirmar e ativar no KOVIAN/);
  assert.doesNotMatch(panel, /handleCreateSampleMfitPreview/);
});
test("Workout draft API validates exercise counts and prescription bounds server-side", () => {
  assert.match(trainerController, /validateWorkoutExercises\(request\.exercises\(\)\)/);
  assert.match(trainerController, /exercises\.size\(\) > 40/);
  assert.match(trainerController, /exercise\.sets\(\) > 30/);
  assert.match(trainerController, /exercise\.restSeconds\(\) > 900/);
});
test("MFIT approval and reconciliation reject invalid terminal-state transitions", () => {
  assert.match(mfitAdapter, /Only a PREVIEWED MFIT operation can be approved/);
  assert.match(mfitAdapter, /MFIT operation changed while approval was being recorded/);
  assert.match(mfitAdapter, /Only pending MFIT operations can be reconciled/);
  assert.match(mfitAdapter, /WHERE tenant_id = \? AND id = \?/);
});
test("KOVIAN workout activation is serialized and only permits non-empty DRAFT plans", () => {
  assert.match(trainerController, /AND status = 'DRAFT'/);
  assert.match(trainerController, /jsonb_array_length\(exercises_json\) > 0/);
  assert.match(panel, /disabled=\{workoutBusy \|\| workout\.exercises\.length === 0\}/);
  assert.match(panel, /if \(workoutBusy\) return;/);
});
test("MFIT reconciliation cannot bypass approval and preserves operation summaries", () => {
  assert.match(mfitAdapter, /ON CONFLICT \(tenant_id, idempotency_key\) DO NOTHING/);
  assert.match(mfitAdapter, /payload exceeds the 64 KB safety limit/);
  assert.match(mfitAdapter, /Allowed: MARK_CONFLICT, REJECT/);
  assert.doesNotMatch(mfitAdapter, /case "APPROVE_PENDING"/);
  assert.match(mfitAdapter, /preview_payload = jsonb_set\(/);
});
test("Trainer MFIT status reflects the persisted tenant MCP connection and never fabricates provider readiness", () => {
  assert.match(mfitAdapter, /getConnectionStatus\(UUID tenantId\)/);
  assert.match(mfitAdapter, /MCP_TOKEN_/);
  assert.match(mfitAdapter, /MCP_AUTHENTICATED/);
  assert.match(mfitAdapter, /PENDING_SERVER_AUTHORIZATION_AND_SCHEMA_VALIDATION/);
  assert.match(trainerController, /getConnectionStatus\(membership\.tenantId\(\)\)/);
});
test("MFIT cancellation is idempotent and independent of the recent-operations window", () => {
  assert.match(mfitAdapter, /findOperationById\(tenantId, operationId\)/);
  assert.match(mfitAdapter, /Only pending MFIT operations can be cancelled/);
});
test("MFIT local previews cannot be client-forged as provider-executed previews", () => {
  assert.match(mfitAdapter, /capability\.readOnly\(\)/);
  assert.match(mfitAdapter, /safePayload\.put\("providerPreviewExecuted", false\)/);
  assert.match(mfitAdapter, /safePayload\.put\("previewOrigin", "KOVIAN_LOCAL"\)/);
});
test("MFIT idempotency keys remain server-side and are not exposed in the trainer UI", () => {
  assert.match(mfitAdapter, /@JsonIgnore/);
  assert.doesNotMatch(panel, /op\.idempotencyKey/);
  assert.doesNotMatch(panel, /Idempotência:/);
});
test("Trainer MFIT connection card distinguishes authentication from pending authorization", () => {
  assert.match(panel, /Conexão MFIT autenticada/);
  assert.match(panel, /Aguardando autorização MFIT/);
  assert.match(panel, /overview\.mfit\.transport/);
  assert.doesNotMatch(panel, /Conectado ao backend/);
});