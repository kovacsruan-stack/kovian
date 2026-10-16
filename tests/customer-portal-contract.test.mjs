import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

const migration = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V7__customer_portal_identity.sql', import.meta.url), 'utf8');
const invitationGuard = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V9__customer_portal_invitation_guard.sql', import.meta.url), 'utf8');
const controller = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/customer/CustomerPortalController.java', import.meta.url), 'utf8');
const page = readFileSync(new URL('../src/CustomerPortalPage.tsx', import.meta.url), 'utf8');
const authGate = readFileSync(new URL('../src/AuthGate.tsx', import.meta.url), 'utf8');
const api = readFileSync(new URL('../src/lib/api.ts', import.meta.url), 'utf8');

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


test('customer portal is reachable through validated OIDC routing without requiring a staff workspace', () => {
  assert.ok(authGate.includes('customerPortalSlugFromPath'));
  assert.ok(authGate.includes('if (!user || !user.access_token || portalSlug) return'));
  assert.ok(authGate.includes('kovian:portal-return-path'));
  assert.ok(authGate.includes('kovian:portal-invitation-token'));
  assert.ok(authGate.includes('if (portalSlug) return <CustomerPortalPage'));
});

test('customer portal exposes only server-backed profile, appointment and credit data', () => {
  assert.ok(api.includes('export function getCustomerPortalMe'));
  assert.ok(api.includes('export function listCustomerPortalBookings'));
  assert.ok(api.includes('export function listCustomerPortalCredits'));
  assert.ok(api.includes('export function linkCustomerPortalIdentity'));
  assert.ok(page.includes('getCustomerPortalMe(tenantSlug, options)'));
  assert.ok(page.includes('listCustomerPortalBookings(tenantSlug, options)'));
  assert.ok(page.includes('listCustomerPortalCredits(tenantSlug, options)'));
  assert.ok(page.includes('linkCustomerPortalIdentity(token, options)'));
  assert.ok(page.includes('Contact your service provider to cancel or reschedule.'));
  assert.doesNotMatch(page, /localStorage|DEMO-|mock/i);
});

test('portal invitation tokens are bounded, sent only to the API, and removed after linking', () => {
  assert.ok(api.includes('/^[A-Za-z0-9_-]{32,128}$/'));
  assert.ok(page.includes('sessionStorage.getItem("kovian:portal-invitation-token")'));
  assert.ok(page.includes('sessionStorage.removeItem("kovian:portal-invitation-token")'));
  assert.ok(page.includes('window.history.replaceState'));
  assert.doesNotMatch(page, /console\\.(log|info|debug).*invitationToken/);
});

test('database prevents concurrent outstanding invitations for one customer', () => {
  assert.ok(invitationGuard.includes('uq_customer_portal_one_outstanding_invitation'));
  assert.match(invitationGuard, /ROW_NUMBER\(\) OVER/);
  assert.match(invitationGuard, /SET revoked_at = now\(\)/);
  assert.match(invitationGuard, /r\.position > 1/);
  assert.match(invitationGuard, /ON customer_portal_invitations\(tenant_id, customer_id\)/);
  assert.match(invitationGuard, /WHERE consumed_at IS NULL AND revoked_at IS NULL/);
  assert.match(controller, /WHERE tenant_id = \? AND customer_id = \? AND consumed_at IS NULL AND revoked_at IS NULL/);
  assert.match(controller, /FOR UPDATE/);
});


test('staff can issue a one-time invitation from an active customer record without logging the secret', () => {
  assert.ok(api.includes('export function createCustomerPortalInvitation'));
  assert.ok(api.includes('export function revokeCustomerPortalIdentity'));
  assert.ok(authGate.includes('createCustomerPortalInvitation(selected.tenantSlug, customer.id, apiOptions)'));
  assert.ok(authGate.includes('item.status==="ACTIVE"&&<button'));
  assert.ok(authGate.includes('!item.email'));
  assert.ok(authGate.includes('#invite='));
  assert.ok(authGate.includes('role="dialog"'));
  assert.ok(authGate.includes('shown only once'));
  assert.ok(authGate.includes('navigator.clipboard.writeText(portalInvitation.portalUrl)'));
  assert.doesNotMatch(authGate, /console\\.(log|info|debug).*portalInvitation/);
});
