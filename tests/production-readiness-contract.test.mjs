import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const read = (path) => readFileSync(new URL(path, import.meta.url), "utf8");
const render = read("../render.yaml");
const application = read("../apps/api/src/main/resources/application.yml");
const envExample = read("../apps/api/env.example");
const releaseGuide = read("../docs/PRODUCTION_READINESS_GATES.md");

test("production blueprint requires OIDC and keeps risky integrations disabled", () => {
  assert.match(render, /key: KOVIAN_OIDC_ISSUER_URI\s+sync: false/);
  assert.match(render, /key: KOVIAN_API_AUDIENCE\s+value: kovian-api/);
  assert.match(render, /key: KOVIAN_CORS_ALLOWED_ORIGINS\s+sync: false/);
  assert.match(render, /key: KOVIAN_API_DOCS_ENABLED\s+value: "false"/);
  assert.match(render, /key: KOVIAN_GEMINI_ENABLED\s+value: "false"/);
  assert.match(render, /key: KOVIAN_EMAIL_ENABLED\s+value: "false"/);
  assert.match(render, /key: KOVIAN_STRIPE_LIVE_BILLING_ENABLED\s+value: "false"/);
});

test("production database config separates runtime and Flyway credentials", () => {
  assert.match(application, /flyway:[\s\S]*user: \$\{KOVIAN_FLYWAY_DATABASE_USERNAME:/);
  assert.match(application, /password: \$\{KOVIAN_FLYWAY_DATABASE_PASSWORD:/);
  assert.match(render, /key: KOVIAN_DATABASE_USERNAME\s+sync: false/);
  assert.match(render, /key: KOVIAN_DATABASE_PASSWORD\s+sync: false/);
  assert.match(render, /key: KOVIAN_FLYWAY_DATABASE_USERNAME[\s\S]*property: user/);
  assert.match(render, /key: KOVIAN_FLYWAY_DATABASE_PASSWORD[\s\S]*property: password/);
  assert.match(envExample, /KOVIAN_FLYWAY_DATABASE_USERNAME=/);
  assert.match(envExample, /KOVIAN_FLYWAY_DATABASE_PASSWORD=/);
});

test("release documentation blocks launch until identity and tenant isolation are verified", () => {
  assert.match(releaseGuide, /Do not call KOVIAN ready for real-user testing until Gates 1–5 have evidence/);
  assert.match(releaseGuide, /BYPASSRLS/);
  assert.match(releaseGuide, /ruannpersonal@gmail\.com/);
  assert.match(releaseGuide, /kovacsruan@gmail\.com/);
  assert.match(releaseGuide, /client secrets/);
});
