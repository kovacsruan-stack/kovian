import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const authGate = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
const styles = readFileSync(new URL("../src/styles.css", import.meta.url), "utf8");
const panel = readFileSync(new URL("../src/components/TrainerModulePanel.tsx", import.meta.url), "utf8");
const api = readFileSync(new URL("../src/lib/api.ts", import.meta.url), "utf8");
const registry = readFileSync(new URL("../registry/integrations.yaml", import.meta.url), "utf8");
const mfitContract = JSON.parse(readFileSync(new URL("../contracts/mfit-mcp-capability-catalog-v1.json", import.meta.url), "utf8"));

test("Treinador Ruan is exposed as a native authenticated workspace area", () => {
  assert.match(authGate, /"trainer"/);
  assert.match(authGate, /TrainerModulePanel/);
  assert.match(authGate, /Treinador/);
  assert.ok(styles.includes('.live-content[data-active-area="trainer"] [data-module]:not([data-module="trainer"])'));
});

test("MFIT panel does not claim a live connection or execute external writes", () => {
  assert.match(panel, /Não conectado ao backend/);
  assert.match(panel, /não compartilha automaticamente credenciais/);
  assert.match(panel, /Nenhuma consulta ou alteração externa é executada/);
  assert.match(api, /getTrainerModuleOverview/);
  assert.match(api, /DOCUMENTED_NOT_CONNECTED/);
});

test("MFIT is registered through the governed KOVIAN integration boundary", () => {
  assert.ok(registry.includes("id: mfit-personal, producer: mfit-personal, consumer: [kovian, kovi-ai], mode: mcp-adapter"));
  assert.equal(mfitContract.id, "mfit-mcp-capability-catalog-v1");
  assert.equal(mfitContract.status, "discovered-not-connected");
  assert.equal(mfitContract.authorization.chatgptSessionReusableByBackend, false);
  assert.equal(mfitContract.schemaStatus, "unverified");
  assert.equal(mfitContract.integrationBoundary.tenantIsolationRequired, true);
  assert.equal(mfitContract.constraints.writesRequirePreviewAndHumanApproval, true);
});
