import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import test from "node:test";

const blueprint = await readFile(new URL("../deploy/render/studio-rk-pilot.yaml", import.meta.url), "utf8");
const apiConfig = await readFile(new URL("../apps/api/src/main/resources/application.yml", import.meta.url), "utf8");
const readinessController = await readFile(new URL("../apps/api/src/main/java/com/kovian/api/health/ReadinessController.java", import.meta.url), "utf8");

test("Studio RK Render pilot is isolated, free, and never deploys automatically", () => {
  assert.match(blueprint, /name: kovian-api-studio-rk-pilot/);
  assert.match(blueprint, /plan: free/);
  assert.match(blueprint, /autoDeploy: false/);
  assert.match(blueprint, /branch: feat\/studio-rk-live-mvp-20261106/);
  assert.doesNotMatch(blueprint, /^databases:/m);
  assert.doesNotMatch(blueprint, /fromDatabase:|generateValue:/);
});

test("Studio RK Render pilot requires database and identity settings as dashboard secrets", () => {
  for (const key of [
    "KOVIAN_DATABASE_URL",
    "KOVIAN_DATABASE_USERNAME",
    "KOVIAN_DATABASE_PASSWORD",
    "KOVIAN_OIDC_ISSUER_URI",
    "KOVIAN_CORS_ALLOWED_ORIGINS",
  ]) {
    const entry = new RegExp(`- key: ${key}\\s+sync: false`);
    assert.match(blueprint, entry);
  }
  assert.match(blueprint, /KOVIAN_STRIPE_LIVE_BILLING_ENABLED\s+value: "false"/);
  assert.match(blueprint, /KOVIAN_EMAIL_ENABLED\s+value: "false"/);
  assert.match(blueprint, /KOVIAN_GEMINI_ENABLED\s+value: "false"/);
  assert.match(blueprint, /KOVIAN_API_DOCS_ENABLED\s+value: "false"/);
});
