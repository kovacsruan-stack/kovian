import fs from "node:fs";
import path from "node:path";

const root = path.resolve(import.meta.dirname, "..");
const json = (p) => JSON.parse(fs.readFileSync(path.join(root, p), "utf8"));
const fail = (message) => { console.error(`PLATFORM_CONTRACT_FAIL: ${message}`); process.exitCode = 1; };
const manifests = ["kovian","kovi-ai"].map(id => json(`products/${id}/manifest.json`));
const contracts = ["autonomous-factory-v1","agent-runtime-v1","knowledge-entry-v1","digital-twin-v1","release-v1"].map(id => json(`contracts/${id}.json`));
const productDefinition = json("registry/contracts/product-definition-v1.json");
const moduleText = fs.readFileSync(path.join(root, "registry", "modules.yaml"), "utf8");
const modules = new Set([...moduleText.matchAll(/id:\s*([a-z0-9-]+)/g)].map(m => m[1]));
const moduleDefinitions = new Map([...moduleText.matchAll(/^\s*-\s*\{([^}]+)\}\s*$/gm)].map(([, fields]) => {
  const definition = Object.fromEntries([...fields.matchAll(/([A-Za-z][A-Za-z0-9]*):\s*(?:"([^"]*)"|([^,]+))/g)]
    .map(([, key, quoted, plain]) => [key, (quoted ?? plain).trim()]));
  return [definition.id, definition];
}));
const requireModuleContract = (id, expected) => {
  const definition = moduleDefinitions.get(id);
  if (!definition) {
    fail(`required module contract missing: ${id}`);
    return;
  }
  for (const [key, value] of Object.entries(expected)) {
    if (definition[key] !== String(value)) fail(`${id}: expected ${key}=${value}, received ${definition[key] ?? "undefined"}`);
  }
};
const required = new Set(["kovian","kovi-ai"]);
for (const p of manifests) {
  if (!required.has(p.id)) fail(`unknown canonical product ${p.id}`);
  for (const m of p.modules ?? []) if (!modules.has(m)) fail(`${p.id}: unresolved module ${m}`);
}
const map = new Map(manifests.map(p => [p.id,p]));
if (map.get("kovian")?.whiteLabel !== true) fail("Kovian must be white-label");
if (map.get("kovi-ai")?.whiteLabel !== false) fail("KOVI AI is an embedded platform, not a white-label tenant product");
if (map.get("kovi-ai")?.separateProductShell !== false) fail("KOVI AI must not introduce a separate product shell");
if (map.get("kovian")?.sourceOfTruth !== "operations") fail("Kovian operations source-of-truth invariant");
if (map.get("kovian")?.salesModel !== "service-and-contract-linked") fail("Kovian generic service/contract sales model invariant");
if (map.get("kovian")?.finance?.sourceOfTruth !== "finance-domain") fail("Finance domain must remain the ledger source of truth");
if (map.get("kovian")?.finance?.allowDirectLedgerWrites !== false) fail("Kovian must not allow direct ledger writes");
if (map.get("kovian")?.finance?.requiresIdempotency !== true) fail("Finance mutations must require idempotency");
if (!map.get("kovian")?.modules?.includes("enterprise-finance")) fail("Kovian must consume the shared enterprise-finance module");
for (const personalModule of ["personal-finance", "transactions", "budgets", "goals"]) {
  if (map.get("kovian")?.modules?.includes(personalModule)) fail(`personal-finance module must not leak into Kovian core: ${personalModule}`);
}
for (const fitnessModule of ["fitness-training", "fitness-memberships", "fitness-assessments"]) {
  if (map.get("kovian")?.modules?.includes(fitnessModule)) fail(`legacy Fitness module must not leak into generic Kovian core: ${fitnessModule}`);
  requireModuleContract(fitnessModule, { owner: "kovian-fitness", scope: "migration-reference", lifecycle: "legacy-only", whiteLabelSafe: false });
}
requireModuleContract("enterprise-finance", { owner: "core", scope: "shared", whiteLabelSafe: true });
for (const personalModule of ["personal-finance", "transactions", "budgets", "goals"]) {
  requireModuleContract(personalModule, { owner: "kovian-finance", scope: "personal", whiteLabelSafe: false });
}

if (map.get("kovian")?.koviAI?.embedded !== true || map.get("kovian")?.koviAI?.requiresTenantContext !== true) fail("Kovi AI must be embedded and tenant-aware");
if (map.get("kovian")?.koviAI?.requiresAudit !== true) fail("Kovi AI actions must be auditable");
if (map.get("kovian")?.koviAI?.confirmConsequentialActions !== true) fail("Consequential Kovi AI actions must require confirmation");
for (const platformModule of ["ai-orchestration", "agent-runtime", "project-factory", "autonomous-development", "evaluation", "knowledge"]) {
  requireModuleContract(platformModule, { owner: "kovi-ai", scope: "platform", whiteLabelSafe: true });
}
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
