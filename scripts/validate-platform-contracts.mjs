import fs from "node:fs";
import path from "node:path";

const root = path.resolve(import.meta.dirname, "..");
const json = (p) => JSON.parse(fs.readFileSync(path.join(root, p), "utf8"));
const fail = (message) => { console.error(`PLATFORM_CONTRACT_FAIL: ${message}`); process.exitCode = 1; };
const manifests = ["kovian","kovi-ai"].map(id => json(`products/${id}/manifest.json`));
const contracts = ["autonomous-factory-v1","agent-runtime-v1","knowledge-entry-v1","digital-twin-v1","release-v1"].map(id => json(`contracts/${id}.json`));
const productDefinition = json("registry/contracts/product-definition-v1.json");
const trainerModuleContract = json("contracts/trainer-ruan-module-v1.json");
const mfitCapabilityContract = json("contracts/mfit-mcp-capability-catalog-v1.json");
const moduleText = fs.readFileSync(path.join(root, "registry", "modules.yaml"), "utf8");
const capabilityText = fs.readFileSync(path.join(root, "registry", "capabilities.yaml"), "utf8");
const integrationText = fs.readFileSync(path.join(root, "registry", "integrations.yaml"), "utf8");
const modules = new Set([...moduleText.matchAll(/id:\s*([a-z0-9-]+)/g)].map(m => m[1]));
const required = new Set(["kovian","kovi-ai"]);
for (const p of manifests) {
  if (!required.has(p.id)) fail(`unknown canonical product ${p.id}`);
  for (const m of p.modules ?? []) if (!modules.has(m)) fail(`${p.id}: unresolved module ${m}`);
}
const map = new Map(manifests.map(p => [p.id,p]));
if (map.get("kovian")?.whiteLabel !== true) fail("Kovian must be white-label");
if (map.get("kovi-ai")?.whiteLabel !== false) fail("KOVI AI is an embedded platform, not a white-label tenant product");
if (map.get("kovian")?.sourceOfTruth !== "operations") fail("Kovian operations source-of-truth invariant");
if (map.get("kovian")?.salesModel !== "service-and-contract-linked") fail("Kovian generic service/contract sales model invariant");
if (map.get("kovian")?.finance?.allowDirectLedgerWrites !== false) fail("Kovian must not allow direct ledger writes");
if (map.get("kovian")?.koviAI?.embedded !== true || map.get("kovian")?.koviAI?.requiresTenantContext !== true) fail("Kovi AI must be embedded and tenant-aware");
if (!map.get("kovian")?.modules?.includes("trainer-ruan")) fail("Treinador Ruan module must be registered in KOVIAN");
const trainerModule = map.get("kovian")?.optionalVerticalModules?.find(module => module.id === "trainer-ruan");
if (trainerModule?.featureFlag !== "trainer-ruan-enabled") fail("Treinador Ruan must remain behind its workspace feature flag");
for (const capability of ["fitness-domain", "trainer-ruan-intelligence", "agent-runtime"]) {
  if (!trainerModule?.requiredCapabilities?.includes(capability)) fail(`Treinador Ruan required capability missing: ${capability}`);
}
if (trainerModule?.contract !== trainerModuleContract.id) fail("Treinador Ruan optional module must reference its versioned contract");
if (trainerModuleContract.featureFlag !== trainerModule.featureFlag) fail("Treinador Ruan feature flag must match its contract");
if (trainerModuleContract.id !== "trainer-ruan-module-v1" || trainerModuleContract.domainOwner !== "kovian-fitness" || trainerModuleContract.reasoningOwner !== "kovi-ai") fail("invalid Treinador Ruan domain ownership contract");
if (trainerModuleContract.authorization?.aiDirectDatabaseAccess !== false) fail("Treinador Ruan AI must not have direct database access");
if (trainerModuleContract.authorization?.federationIdentityMappingRequired !== true || trainerModuleContract.authorization?.identityMappingStatus !== "pending-validation") fail("KOVIAN↔KOVI identity mapping must remain an explicit integration gate");
if (mfitCapabilityContract.status !== "discovered-not-connected" || mfitCapabilityContract.schemaStatus !== "unverified") fail("MFIT adapter cannot be marked connected before authorization and schema validation");
if (mfitCapabilityContract.chatConnector?.status !== "available-in-current-assistant-session") fail("MFIT ChatGPT connector status must be scoped to the current assistant session");
if (mfitCapabilityContract.backendAdapter?.status !== "not-connected") fail("MFIT backend adapter must remain not connected until server authorization is validated");
if (mfitCapabilityContract.authorization?.chatgptSessionReusableByBackend !== false) fail("ChatGPT session must never be reused by the backend");
if (mfitCapabilityContract.capabilities?.length !== 18 || new Set(mfitCapabilityContract.capabilities).size !== 18) fail("MFIT capability catalog must contain 18 unique audited capabilities");
if (!moduleText.includes("id: trainer-ruan") || !moduleText.includes("domainOwner: kovian-fitness")) fail("Trainer Ruan module ownership must be registered");
if (!capabilityText.includes("trainer-ruan-intelligence:")) fail("Trainer Ruan intelligence capability must be registered");
if (!integrationText.includes("id: mfit-personal") || !integrationText.includes("status: discovered-not-connected")) fail("MFIT provider must remain registered but disconnected");

for (const excluded of ["workout-prescriptions","fitness-assessments","nutrition-plans","body-measurements"]) {
  if (!map.get("kovian")?.excludedFromCore?.includes(excluded)) fail(`fitness-specific capability must be excluded: ${excluded}`);
}
for (const c of contracts) if (c.schemaVersion !== 1 || !c.id) fail(`invalid contract ${c.id ?? "unknown"}`);
if (productDefinition.schemaVersion !== 1 || productDefinition.id !== "product-definition-v1") fail("invalid product-definition-v1 contract");
for (const field of ["id","edition","modules","permissions","branding","workflows","integrations","features"]) {
  if (!productDefinition.required?.includes(field)) fail(`product-definition-v1 required field missing: ${field}`);
}
for (const edition of ["platform", "personal", "vertical"]) {
  if (!productDefinition.editionValues?.includes(edition)) fail(`product-definition-v1 edition missing: ${edition}`);
}
for (const rule of [
  "registered module versions only",
  "white-label requires tenant branding policy",
  "production activation requires release evidence",
  "source-of-truth ownership is mandatory",
]) {
  if (!productDefinition.rules?.includes(rule)) fail(`product-definition-v1 rule missing: ${rule}`);
}
if (new Set(productDefinition.required ?? []).size !== productDefinition.required?.length) fail("product-definition-v1 required fields contain duplicates");
if (!contracts.find(c => c.id === "autonomous-factory-v1")?.invariants?.persistentJournal) fail("persistent journal invariant missing");
if (!contracts.find(c => c.id === "agent-runtime-v1")?.rules?.defaultDeny) fail("agent default-deny invariant missing");
if (!contracts.find(c => c.id === "release-v1")?.rollback?.required) fail("release rollback invariant missing");
if (process.exitCode) process.exit();
console.log(JSON.stringify({ok:true, canonicalProducts:manifests.length, contracts:contracts.length, registeredModules:modules.size}, null, 2));
