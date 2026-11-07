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
  assert.match(panel, /Não conectado ao backend/);
  assert.match(panel, /não compartilha automaticamente credenciais/);
  assert.match(panel, /Nenhuma consulta ou alteração externa é executada/);
  assert.match(api, /getTrainerModuleOverview/);
  assert.match(api, /DOCUMENTED_NOT_CONNECTED/);
  assert.match(api, /requiresIdempotency/);
  assert.match(api, /requiresReconciliation/);
  assert.match(panel, /Reconciliação antes de repetir/);
});

test("MFIT is registered through the governed KOVIAN integration boundary", () => {
  assert.ok(registry.includes("id: mfit-personal, producer: mfit-personal, consumer: [kovian, kovian-fitness, kovi-ai], mode: mcp-adapter"));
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
  assert.equal(mfitContract.integrationBoundary.domainConsumer, "kovian-fitness");
});

test("Treinador Ruan is registered as an optional vertical module, not shared core", () => {
  assert.equal(trainerContract.id, "trainer-ruan-module-v1");
  assert.equal(trainerContract.hostProduct, "kovian");
  assert.equal(trainerContract.domainOwner, "kovian-fitness");
  assert.equal(trainerContract.reasoningOwner, "kovi-ai");
  assert.match(authGate, /TrainerModulePanel/);
  assert.match(panel, /fitnessFederation/);
  assert.match(api, /fitness.get_student_context/);
  assert.equal(trainerContract.authorization.aiDirectDatabaseAccess, false);
  assert.equal(trainerContract.authorization.federationIdentityMappingRequired, true);
  assert.equal(trainerContract.authorization.identityMappingStatus, "pending-validation");
  assert.ok(productManifest.modules.includes("trainer-ruan"));
  assert.ok(productManifest.optionalVerticalModules.some(module => module.id === "trainer-ruan" && module.featureFlag === "trainer-ruan-enabled" && module.requiredCapabilities.includes("trainer-ruan-intelligence")));
  assert.match(moduleRegistry, /id: trainer-ruan, version: "0.1.0", owner: kovi-ai, domainOwner: kovian-fitness, scope: vertical/);
});
