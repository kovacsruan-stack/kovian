import { readFileSync } from 'node:fs';
import test from 'node:test';
import assert from 'node:assert/strict';

const runner = readFileSync(new URL('../scripts/run-postgres-integration.ps1', import.meta.url), 'utf8');
const documentation = readFileSync(new URL('../docs/LOCAL_POSTGRES_INTEGRATION.md', import.meta.url), 'utf8');

test('local PostgreSQL verification uses an isolated, uniquely named disposable container', () => {
  assert.match(runner, /kovian-pg-it-.*NewGuid/);
  assert.match(runner, /TcpListener.*Loopback, 0/);
  assert.match(runner, /postgres:16-alpine/);
  assert.match(runner, /127\.0\.0\.1:/);
  assert.match(runner, /docker rm --force \$containerName/);
  assert.doesNotMatch(runner, /docker compose down|docker stop \$|docker rm --force \$\(docker ps/i);
});

test('local PostgreSQL verification makes integration skips fatal and restores process environment', () => {
  assert.match(runner, /KOVIAN_TEST_DATABASE_URL/);
  assert.match(runner, /KOVIAN_TEST_DATABASE_USERNAME/);
  assert.match(runner, /KOVIAN_TEST_DATABASE_PASSWORD/);
  assert.match(runner, /\$env:CI = 'true'/);
  assert.match(runner, /mvnw\.cmd -B -ntp clean verify/);
  assert.match(runner, /finally/);
  assert.match(documentation, /does not replace the separate OIDC browser E2E/);
});

test('disposable PostgreSQL creates Supabase platform roles before applying migrations', () => {
  assert.match(runner, /CREATE ROLE anon NOLOGIN/);
  assert.match(runner, /CREATE ROLE authenticated NOLOGIN/);
  assert.match(runner, /CREATE ROLE service_role NOLOGIN BYPASSRLS/);
  assert.match(runner, /Could not initialize Supabase-compatible roles/);
});
