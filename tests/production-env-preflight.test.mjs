import test from "node:test";
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { fileURLToPath } from "node:url";

const command = fileURLToPath(new URL("../scripts/check-production-env.mjs", import.meta.url));
const base = {
  KOVIAN_DATABASE_URL: "jdbc:postgresql://db.example.com:5432/kovian?sslmode=require",
  KOVIAN_DATABASE_USERNAME: "kovian_runtime",
  KOVIAN_DATABASE_PASSWORD: "not-printed-test-secret",
  KOVIAN_FLYWAY_DATABASE_USERNAME: "kovian_migrator",
  KOVIAN_FLYWAY_DATABASE_PASSWORD: "not-printed-migration-secret",
  KOVIAN_OIDC_ISSUER_URI: "https://identity.example.com/",
  KOVIAN_API_AUDIENCE: "kovian-api",
  KOVIAN_CORS_ALLOWED_ORIGINS: "https://kovian-app.vercel.app",
  KOVIAN_API_DOCS_ENABLED: "false",
  KOVIAN_GEMINI_ENABLED: "false",
  KOVIAN_EMAIL_ENABLED: "false",
  KOVIAN_STRIPE_LIVE_BILLING_ENABLED: "false",
};

function run(env) {
  return spawnSync(process.execPath, [command], {
    encoding: "utf8",
    env: { ...env },
  });
}

test("production preflight accepts a complete secure configuration", () => {
  const result = run({ ...process.env, ...base });
  assert.equal(result.status, 0, result.stderr);
  assert.match(result.stdout, /KOVIAN_PRODUCTION_PREFLIGHT_PASSED/);
  assert.doesNotMatch(result.stdout + result.stderr, /not-printed-test-secret|not-printed-migration-secret/);
});

test("production preflight rejects missing identity and database configuration", () => {
  const env = { ...process.env, ...base };
  delete env.KOVIAN_OIDC_ISSUER_URI;
  delete env.KOVIAN_DATABASE_PASSWORD;
  delete env.KOVIAN_FLYWAY_DATABASE_PASSWORD;
  const result = run(env);
  assert.equal(result.status, 1);
  assert.match(result.stderr, /Missing required variable: KOVIAN_OIDC_ISSUER_URI/);
  assert.match(result.stderr, /Missing required variable: KOVIAN_DATABASE_PASSWORD/);
  assert.match(result.stderr, /Missing required variable: KOVIAN_FLYWAY_DATABASE_PASSWORD/);
});

test("production preflight rejects insecure CORS, embedded DB credentials and enabled risky integrations", () => {
  const result = run({
    ...process.env,
    ...base,
    KOVIAN_DATABASE_URL: "jdbc:postgresql://user:pass@db.example.com:5432/kovian?sslmode=disable",
    KOVIAN_CORS_ALLOWED_ORIGINS: "https://kovian-app.vercel.app,https://evil.example/path",
    KOVIAN_GEMINI_ENABLED: "true",
  });
  assert.equal(result.status, 1);
  assert.match(result.stderr, /must not embed credentials/);
  assert.match(result.stderr, /must require TLS/);
  assert.match(result.stderr, /exact HTTPS origin/);
  assert.match(result.stderr, /KOVIAN_GEMINI_ENABLED must be false/);
});

test("production preflight rejects shared runtime and migration database users", () => {
  const result = run({
    ...process.env,
    ...base,
    KOVIAN_FLYWAY_DATABASE_USERNAME: "kovian_runtime",
  });
  assert.equal(result.status, 1);
  assert.match(result.stderr, /must differ from the Flyway migration user/);
});

test("production preflight rejects non-HTTPS issuers and ambiguous API audiences", () => {
  const result = run({
    ...process.env,
    ...base,
    KOVIAN_OIDC_ISSUER_URI: "http://identity.example.com",
    KOVIAN_API_AUDIENCE: "kovian-api,another-api",
  });
  assert.equal(result.status, 1);
  assert.match(result.stderr, /KOVIAN_OIDC_ISSUER_URI must be an HTTPS issuer URL/);
  assert.match(result.stderr, /KOVIAN_API_AUDIENCE must be one non-empty audience value/);
});

test("production preflight rejects a JDBC URL without a database name", () => {
  const result = run({
    ...process.env,
    ...base,
    KOVIAN_DATABASE_URL: "jdbc:postgresql://db.example.com/?sslmode=require",
  });
  assert.equal(result.status, 1);
  assert.match(result.stderr, /must include a database host and name/);
});


test("production preflight rejects duplicate TLS mode parameters", () => {
  const result = run({
    ...process.env,
    ...base,
    KOVIAN_DATABASE_URL: "jdbc:postgresql://db.example.com:5432/kovian?sslmode=require&sslmode=disable",
  });
  assert.equal(result.status, 1);
  assert.match(result.stderr, /must require TLS/);
});

test("production preflight rejects blank or non-false release-gated feature flags", () => {
  for (const value of ["", "true", "yes"]) {
    const result = run({ ...process.env, ...base, KOVIAN_EMAIL_ENABLED: value });
    assert.equal(result.status, 1, `expected value ${JSON.stringify(value)} to fail`);
    assert.match(result.stderr, /KOVIAN_EMAIL_ENABLED must be false/);
  }
});

test("production preflight compares database role names without case or whitespace ambiguity", () => {
  const result = run({
    ...process.env,
    ...base,
    KOVIAN_DATABASE_USERNAME: "KOVIAN_RUNTIME ",
    KOVIAN_FLYWAY_DATABASE_USERNAME: "kovian_runtime",
  });
  assert.equal(result.status, 1);
  assert.match(result.stderr, /must differ from the Flyway migration user/);
});
