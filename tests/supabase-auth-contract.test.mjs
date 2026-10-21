import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const read = (path) => readFileSync(new URL(path, import.meta.url), "utf8");
const controller = read("../apps/api/src/main/java/com/kovian/api/security/AuthSessionController.java");
const security = read("../apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java");
const application = read("../apps/api/src/main/resources/application.yml");
const guide = read("../docs/deployment/SUPABASE_AUTH_API.md");
const deploymentGuide = read("../docs/PRODUCTION_DEPLOYMENT_GUIDE.md");
const projectStatus = read("../docs/PROJECT_STATUS.md");
const renderBlueprint = read("../render.yaml");
const frontend = read("../src/AuthGate.tsx");

test("auth session endpoint exposes only a minimal verified JWT identity snapshot", () => {
  assert.match(controller, /@GetMapping\("\/me"\)/);
  assert.match(controller, /"authenticated", true/);
  assert.match(controller, /"subject", safeClaim\(jwt, "sub"\)/);
  assert.match(controller, /"issuer", jwt.getIssuer\(\) == null/);
  assert.match(controller, /"tokenRole", safeClaim\(jwt, "role"\)/);
  assert.match(controller, /safeClaim\(jwt, "sub"\)\.isBlank\(\)/);
  assert.match(controller, /HttpStatus\.UNAUTHORIZED/);
  assert.match(controller, /Boolean\.TRUE\.equals\(jwt\.getClaim\("email_verified"\)\)/);
  assert.doesNotMatch(controller, /"access_token"|"app_metadata"|"user_metadata"/);
});

test("Supabase setup docs use actual Spring environment variable names", () => {
  assert.match(application, /issuer-uri: \$\{KOVIAN_OIDC_ISSUER_URI:/);
  assert.match(application, /audience: \$\{KOVIAN_API_AUDIENCE:/);
  assert.match(application, /allowed-origins: \$\{KOVIAN_CORS_ALLOWED_ORIGINS:/);
  for (const variable of ["KOVIAN_OIDC_ISSUER_URI", "KOVIAN_API_AUDIENCE", "KOVIAN_CORS_ALLOWED_ORIGINS"]) {
    assert.ok(guide.includes(variable), `missing documented variable ${variable}`);
  }
  assert.doesNotMatch(guide, /KOVIAN_SECURITY_ISSUER_URI|KOVIAN_SECURITY_AUDIENCE|KOVIAN_SECURITY_CORS_ALLOWED_ORIGINS/);
  assert.match(renderBlueprint, /key: KOVIAN_OIDC_ISSUER_URI[\s\S]*?sync: false/);
  assert.match(renderBlueprint, /key: KOVIAN_API_AUDIENCE[\s\S]*?sync: false/);
  assert.match(deploymentGuide, /VITE_KOVIAN_OIDC_AUTHORITY/);
  assert.match(deploymentGuide, /VITE_KOVIAN_OIDC_CLIENT_ID/);
  assert.match(projectStatus, /PR #49.*open and unmerged/);
  assert.match(projectStatus, /frontend has not been migrated to Supabase/);
  assert.match(projectStatus, /Do not merge or deploy PR #49 as a completed login fix/);
  assert.doesNotMatch(projectStatus, /Web is still demo-only and uses localStorage; it has no authenticated API integration/);
  assert.match(projectStatus, /The frontend has an OIDC-authenticated API path when correctly configured/);
});

test("Supabase integration is not falsely advertised as end-to-end before frontend migration", () => {
  assert.match(guide, /does \*\*not\*\* yet replace the current browser login/);
  assert.match(frontend, /oidc-client-ts/);
  assert.match(frontend, /VITE_KOVIAN_OIDC_AUTHORITY/);
  assert.match(security, /authorize\.anyRequest\(\)\.denyAll\(\)/);
});

test("tenant access must never be granted from token role or email alone", () => {
  assert.match(guide, /Never grant tenant access solely from an email claim or a tenant slug supplied by the browser/);
  assert.match(guide, /membership provisioning is absent, the API must deny tenant-scoped access/);
});
