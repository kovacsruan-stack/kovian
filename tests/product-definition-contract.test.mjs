import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";

const root = path.resolve(import.meta.dirname, "..");
const readJson = (p) => JSON.parse(fs.readFileSync(path.join(root, p), "utf8"));
const kovian = readJson("products/kovian/manifest.json");
const koviAI = readJson("products/kovi-ai/manifest.json");
const productDefinition = readJson("registry/contracts/product-definition-v1.json");
const modulesText = fs.readFileSync(path.join(root, "registry", "modules.yaml"), "utf8");
const moduleIds = new Set([...modulesText.matchAll(/id:\s*([a-z0-9-]+)/g)].map(m => m[1]));

test("product definition contract declares unique required fields, supported editions and governance rules", () => {
  assert.equal(productDefinition.schemaVersion, 1);
  assert.deepEqual(productDefinition.editionValues, ["platform", "personal", "vertical"]);
  assert.deepEqual(productDefinition.required, ["id", "edition", "modules", "permissions", "branding", "workflows", "integrations", "features"]);
  assert.equal(new Set(productDefinition.required).size, productDefinition.required.length);
  for (const rule of [
    "registered module versions only",
    "white-label requires tenant branding policy",
    "production activation requires release evidence",
    "source-of-truth ownership is mandatory",
  ]) assert.ok(productDefinition.rules.includes(rule), rule);
});

test("one canonical white-label Kovian product and one embedded AI platform", () => {
  assert.equal(kovian.id, "kovian");
  assert.equal(kovian.lifecycle, "canonical");
  assert.equal(kovian.whiteLabel, true);
  assert.equal(koviAI.id, "kovi-ai");
  assert.equal(koviAI.whiteLabel, false);
  assert.equal(kovian.koviAI.embedded, true);
  assert.equal(kovian.koviAI.separateProductShell, false);
});

test("all unified Kovian modules resolve to registered modules", () => {
  for (const id of kovian.modules) assert.ok(moduleIds.has(id), `kovian -> ${id}`);
});

test("white-label configuration and finance ownership are explicit", () => {
  assert.equal(kovian.branding.source, "authenticated-tenant");
  assert.equal(kovian.branding.clientStorageIsPreviewOnly, true);
  assert.equal(kovian.finance.module, "enterprise-finance");
  assert.equal(kovian.finance.allowDirectLedgerWrites, false);
  assert.equal(kovian.finance.requiresIdempotency, true);
});

test("fitness-only capabilities are excluded from the shared product", () => {
  for (const id of ["workout-prescriptions","exercise-library","workout-logs","fitness-assessments","body-measurements","nutrition-plans","progress-photos","personal-records"]) {
    assert.ok(kovian.excludedFromCore.includes(id), id);
  }
});

test("legacy product manifests are migration references, not canonical shells", () => {
  for (const id of ["kovian-gestao","kovian-fitness","kovian-finance"]) {
    const legacy = readJson(`products/${id}/manifest.json`);
    assert.equal(legacy.lifecycle, "migration-reference", id);
    assert.equal(legacy.replacedBy, "kovian", id);
  }
});
