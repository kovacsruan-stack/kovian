import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

const migration = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V7__customer_portal_identity.sql', import.meta.url), 'utf8');
const controller = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/customer/CustomerPortalController.java', import.meta.url), 'utf8');

test('customer portal invitations and identities are expiring, one-time and auditable', () => {
  assert.ok(migration.includes('token_digest BYTEA NOT NULL UNIQUE'));
  assert.ok(migration.includes('expires_at TIMESTAMPTZ NOT NULL'));
  assert.ok(migration.includes('consumed_at'));
  assert.ok(migration.includes('revoked_at'));
  assert.ok(migration.includes('customer_portal_identity_events'));
  assert.ok(migration.includes("event_type IN ('INVITED', 'LINKED', 'REVOKED')"));
  assert.ok(migration.includes('uq_customer_portal_identity_per_customer'));
  assert.ok(migration.includes('uq_customer_portal_identity_per_subject'));
  assert.ok(controller.includes('SecureRandom'));
  assert.ok(controller.includes('MessageDigest.getInstance("SHA-256")'));
  assert.ok(controller.includes('plusSeconds(72 * 60 * 60L)'));
  assert.ok(controller.includes('email_verified'));
  assert.ok(controller.includes('FOR UPDATE OF i, c'));
  assert.ok(controller.includes('@DeleteMapping("/api/tenants/{tenantSlug}/customers/{customerId}/portal-identity")'));
  assert.ok(controller.includes('recordEvent(membership.tenantId(), customerId, "INVITED"'));
  assert.ok(controller.includes('recordEvent(invitation.tenantId(), invitation.customerId(), "LINKED"'));
  assert.ok(controller.includes('recordEvent(membership.tenantId(), customerId, "REVOKED"'));
  assert.ok(controller.includes('consumed_at = now()'));
});

test('portal reads are scoped to the verified identity and linked customer', () => {
  assert.ok(controller.includes('p.identity_issuer = ? AND p.external_subject = ?'));
  assert.ok(controller.includes('@GetMapping("/api/portal/{tenantSlug}/bookings")'));
  assert.ok(controller.includes('@GetMapping("/api/portal/{tenantSlug}/makeup-credits")'));
  assert.ok(controller.includes('WHERE b.tenant_id = ? AND b.customer_id = ?'));
  assert.ok(controller.includes('WHERE tenant_id = ? AND customer_id = ?'));
  assert.ok(controller.includes('LIMIT 100'));
  assert.doesNotMatch(controller, /@RequestParam[^\n]*customerId/i);
});
