import { readFileSync } from 'node:fs';
import test from 'node:test';
import assert from 'node:assert/strict';

const compose = readFileSync(new URL('../docker-compose.oidc-e2e.yml', import.meta.url), 'utf8');
const realm = JSON.parse(readFileSync(new URL('../infra/oidc-e2e/kc-import.json', import.meta.url), 'utf8'));
const authGate = readFileSync(new URL('../apps/web/src/AuthGate.tsx', import.meta.url), 'utf8');
const apiReadme = readFileSync(new URL('../apps/api/README.md', import.meta.url), 'utf8');
const membershipSeed = readFileSync(new URL('../infra/oidc-e2e/seed-memberships.sql', import.meta.url), 'utf8');

test('local OIDC stack uses a disposable database and waits for PostgreSQL before Keycloak', () => {
  assert.match(compose, /127\.0\.0\.1:5432:5432/);
  assert.match(compose, /tmpfs:\s+- \/var\/lib\/postgresql\/data/);
  assert.match(compose, /KC_DB: postgres/);
  assert.match(compose, /KC_DB_SCHEMA: keycloak/);
  assert.match(compose, /10-oidc-schema\.sql:ro/);
  assert.match(compose, /KC_DB_URL: jdbc:postgresql:\/\/postgres:5432\/kovian_e2e/);
  assert.match(compose, /condition: service_healthy/);
  assert.match(compose, /127\.0\.0\.1:8081:8080/);
  assert.doesNotMatch(compose, /0\.0\.0\.0:8081:8080/);
  assert.match(compose, /KC_BOOTSTRAP_ADMIN_USERNAME/);
});

test('local Keycloak realm restricts redirect origins and uses authorization code flow only', () => {
  assert.equal(realm.realm, 'kovian-e2e');
  assert.equal(realm.enabled, true);
  assert.equal(realm.clients.length, 1);
  const client = realm.clients[0];
  assert.equal(client.clientId, 'kovian-web-e2e');
  assert.equal(client.publicClient, true);
  assert.equal(client.standardFlowEnabled, true);
  assert.equal(client.implicitFlowEnabled, false);
  assert.equal(client.directAccessGrantsEnabled, false);
  assert.deepEqual(client.redirectUris, ['http://127.0.0.1:5174/auth/callback', 'http://localhost:5174/auth/callback', 'http://192.168.1.5:5174/auth/callback']);
  assert.deepEqual(client.webOrigins, ['http://127.0.0.1:5174', 'http://localhost:5174', 'http://192.168.1.5:5174']);
  assert.equal(client.protocolMappers[0].config['included.client.audience'], 'kovian-api');
});

test('local test identities are explicitly non-production and never grant tenant access by themselves', () => {
  assert.deepEqual(realm.users.map(user => user.username).sort(), ['e2e-member', 'e2e-owner']);
  assert.ok(realm.users.every(user => user.enabled && user.email.endsWith('@kovian.invalid')));
  assert.equal(realm.users.find(user => user.username === 'e2e-owner').id, 'e2e00000-0000-4000-8000-000000000001');
  assert.equal(realm.users.find(user => user.username === 'e2e-member').id, 'e2e00000-0000-4000-8000-000000000002');
  assert.match(membershipSeed, /http:\/\/127\.0\.0\.1:8081\/realms\/kovian-e2e/);
  assert.match(membershipSeed, /e2e00000-0000-4000-8000-000000000001/);
  assert.match(membershipSeed, /e2e00000-0000-4000-8000-000000000002/);
  assert.match(membershipSeed, /e2e-alpha/);
  assert.match(membershipSeed, /e2e-beta/);
  assert.match(authGate, /const result = await listWorkspaces\(options\)/);
  assert.match(apiReadme, /Membership contracts never create payment rows or ledger mutations/);
  assert.match(apiReadme, /issuer validates token signature, issuer, expiry and standard timestamps/);
});


const e2eRunner = readFileSync(new URL('../scripts/run-oidc-e2e.ps1', import.meta.url), 'utf8');

test('one-command OIDC E2E runner is fail-fast, port-safe and scoped to disposable infrastructure', () => {
  assert.match(e2eRunner, /kovian-oidc-e2e/);
  assert.match(e2eRunner, /Get-NetTCPConnection/);
  assert.match(e2eRunner, /Refusing to start the E2E stack/);
  assert.match(e2eRunner, /\.well-known\/openid-configuration/);
  assert.match(e2eRunner, /api\/health\/ready/);
  assert.match(e2eRunner, /seed-memberships\.sql/);
  assert.match(e2eRunner, /finally\s*\{/);
  assert.match(e2eRunner, /docker compose -p \$composeProject -f \$composeFile down --remove-orphans/);
  assert.match(e2eRunner, /taskkill\.exe \/PID \$process\.Id \/T \/F/);
  assert.doesNotMatch(e2eRunner, /Stop-Process -Name|taskkill\.exe \/IM/);
});


test('persistent API compose requires a supplied database secret and binds PostgreSQL to loopback', () => {
  const persistentCompose = readFileSync(new URL('../apps/api/docker-compose.yml', import.meta.url), 'utf8');
  const envExample = readFileSync(new URL('../apps/api/env.example', import.meta.url), 'utf8');
  assert.match(persistentCompose, /KOVIAN_DATABASE_PASSWORD:\?Set KOVIAN_DATABASE_PASSWORD in apps\/api\/\.env/);
  assert.match(persistentCompose, /127\.0\.0\.1:5433:5432/);
  assert.match(persistentCompose, /KOVIAN_DATABASE_PASSWORD:\?Set KOVIAN_DATABASE_PASSWORD in apps\/api\/\.env/g);
  assert.equal((persistentCompose.match(/KOVIAN_DATABASE_PASSWORD:\?Set KOVIAN_DATABASE_PASSWORD in apps\/api\/\.env/g) ?? []).length, 2);
  assert.doesNotMatch(persistentCompose, /(?:POSTGRES_PASSWORD|KOVIAN_DATABASE_PASSWORD): \$\{KOVIAN_DATABASE_PASSWORD:-/);
  assert.match(envExample, /KOVIAN_DATABASE_PASSWORD=replace-with-a-unique-random-secret-at-least-32-characters/);
});


test('web dev TLS is opt-in, reads certificate material from environment, and keeps HTTP default unchanged', () => {
  const viteConfig = readFileSync(new URL('../apps/web/vite.config.ts', import.meta.url), 'utf8');
  assert.match(viteConfig, /KOVIAN_DEV_TLS_PFX/);
  assert.match(viteConfig, /KOVIAN_DEV_TLS_PFX_PASSWORD/);
  assert.match(viteConfig, /readFileSync\(tlsPfxPath\)/);
  assert.match(viteConfig, /\.\.\.\(https \? \{ https \} : \{\}\)/);
  assert.doesNotMatch(viteConfig, /(?:BEGIN (?:RSA )?PRIVATE KEY|kovian-lan\.pfx|pfx-password\.txt)/i);
  assert.match(viteConfig, /target: "http:\/\/127\.0\.0\.1:8080"/);
});
