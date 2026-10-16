import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

const migration = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V7__customer_portal_identity.sql', import.meta.url), 'utf8');
const controller = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/customer/CustomerPortalController.java', import.meta.url), 'utf8');

test('customer portal links use one-time expiring invitation digests and separate identities', () => {
  assert.match(migration, /token_digest BYTEA NOT NULL UNIQUE/);
  assert.match(migration, /expires_at TIMESTAMPTZ NOT NULL/);
  assert.match(migration, /consumed_at/);
  assert.match(migration, /revoked_at/);
  assert.match(migration, /customer_portal_identities/);
  assert.match(migration, /customer_portal_identity_events/);
  assert.match(migration, /event_type VARCHAR\\(16\\) NOT NULL CHECK \\(event_type IN \\('INVITED', 'LINKED', 'REVOKED'\\)\\)/);
  assert.match(migration, /WHERE revoked_at IS NULL/);
  assert.match(migration, /uq_customer_portal_identity_per_customer/);
  assert.match(migration, /uq_customer_portal_identity_per_subject/);
  assert.match(controller, /SecureRandom/);
  assert.match(controller, /MessageDigest.getInstance\("SHA-256"\)/);
  assert.match(controller, /plusSeconds\(72 \* 60 \* 60L\)/);
  assert.match(controller, /email_verified/);
  assert.match(controller, /FOR UPDATE OF i, c/);
  assert.match(controller, /@DeleteMapping\\("\\/api\\/tenants\\/\\{tenantSlug\\}\\/customers\\/\\{customerId\\}\\/portal-identity"\\)/);
  assert.match(controller, /recordEvent\\(membership\\.tenantId\\(\\), customerId, "INVITED"/);
  assert.match(controller, /recordEvent\\(.*"LINKED"/s);
  assert.match(controller, /recordEvent\\(.*"REVOKED"/s);
  assert.match(controller, /consumed_at = now\(\)/);
});

test('portal reads are derived from the signed-in identity and expose only linked customer data', () => {
  assert.match(controller, /p.identity_issuer = \? AND p.external_subject = \?/);
  assert.match(controller, /@GetMapping\("\/api\/portal\/\{tenantSlug\}\/bookings"\)/);
  assert.match(controller, /@GetMapping\("\/api\/portal\/\{tenantSlug\}\/makeup-credits"\)/);
  assert.match(controller, /WHERE b.tenant_id = \? AND b.customer_id = \?/);
  assert.match(controller, /WHERE tenant_id = \? AND customer_id = \?/);
  assert.match(controller, /LIMIT 100/);
  assert.doesNotMatch(controller, /requestParam.*customerId/i);
});
