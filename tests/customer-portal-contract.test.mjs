import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

const migration = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V7__customer_portal_identity.sql', import.meta.url), 'utf8');
const invitationGuard = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V9__customer_portal_invitation_guard.sql', import.meta.url), 'utf8');
const bookingHistoryIndex = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V10__customer_portal_booking_history_index.sql', import.meta.url), 'utf8');
const portalRateLimits = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V11__customer_portal_rate_limits.sql', import.meta.url), 'utf8');
const controller = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/customer/CustomerPortalController.java', import.meta.url), 'utf8');
const rateLimiter = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/customer/CustomerPortalRateLimiter.java', import.meta.url), 'utf8');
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

test('customer portal is paused in the private desktop operator flow while CustomerPortalPage preserves session-scoped token handling', () => {
  assert.doesNotMatch(authGate, /CustomerPortalPage|CustomerLoginPage|ClientPortalEntry|customerPortalSlug/);
  assert.ok(page.includes('kovian:portal-invitation-token'));
  assert.ok(page.includes('linkCustomerPortalIdentity'));
  assert.ok(page.includes('getCustomerPortalMe'));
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
  assert.doesNotMatch(page, /console\.(log|info|debug).*invitationToken/);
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

test('invitation issuance serializes per customer and rotates prior links before persisting a digest', () => {
  const inviteMethod = controller.slice(
    controller.indexOf('public InvitationView invite('),
    controller.indexOf('@PostMapping("/api/portal/link")')
  );
  assert.match(inviteMethod, /WHERE tenant_id = \? AND id = \? AND status = 'ACTIVE'\s+FOR UPDATE/);
  assert.ok(inviteMethod.indexOf('FOR UPDATE') < inviteMethod.indexOf('UPDATE customer_portal_invitations SET revoked_at = now()'));
  assert.ok(inviteMethod.indexOf('UPDATE customer_portal_invitations SET revoked_at = now()') < inviteMethod.indexOf('INSERT INTO customer_portal_invitations'));
  assert.match(inviteMethod, /token_digest, email_snapshot, expires_at/);
  assert.ok(inviteMethod.includes("membership.tenantId(), customerId, digest, email, Timestamp.from(expiresAt)"));
  assert.match(inviteMethod, /VALUES \(\?, \?, \?, \?, \?\)/);
});

test('portal linking rejects unverified email and consumes invitations once within the transaction', () => {
  const redeemMethod = controller.slice(
    controller.indexOf('public LinkedCustomerView redeem('),
    controller.indexOf('@DeleteMapping("/api/tenants/{tenantSlug}/customers/{customerId}/portal-identity")')
  );
  assert.match(redeemMethod, /String email = verifiedEmail\(authentication\)/);
  const verifiedEmail = controller.slice(
    controller.indexOf('private static String verifiedEmail('),
    controller.indexOf('private static byte[] sha256(')
  );
  assert.match(verifiedEmail, /Boolean\.TRUE\.equals\(verified\)/);
  assert.match(redeemMethod, /i\.expires_at > now\(\)/);
  assert.match(redeemMethod, /FOR UPDATE OF i, c/);
  assert.ok(redeemMethod.indexOf('INSERT INTO customer_portal_identities') < redeemMethod.indexOf('UPDATE customer_portal_invitations SET consumed_at = now()'));
  assert.match(redeemMethod, /consumed_at = now\(\)[\s\S]*?WHERE token_digest = \? AND consumed_at IS NULL AND revoked_at IS NULL AND expires_at > now\(\)/);
  assert.match(redeemMethod, /if \(consumed != 1\)/);
  assert.match(redeemMethod, /recordEvent\(invitation\.tenantId\(\), invitation\.customerId\(\), "LINKED"/);
});

test('revoking a portal identity also revokes outstanding invitation links atomically', () => {
  const revokeMethod = controller.slice(
    controller.indexOf('@DeleteMapping("/api/tenants/{tenantSlug}/customers/{customerId}/portal-identity")'),
    controller.indexOf('@GetMapping("/api/portal/{tenantSlug}/me")')
  );
  const identityRevocation = revokeMethod.indexOf('UPDATE customer_portal_identities SET revoked_at = now()');
  const invitationRevocation = revokeMethod.indexOf('UPDATE customer_portal_invitations SET revoked_at = now()');
  const auditEvent = revokeMethod.indexOf('recordEvent(membership.tenantId(), customerId, "REVOKED"');
  assert.ok(identityRevocation >= 0);
  assert.ok(invitationRevocation > identityRevocation);
  assert.ok(auditEvent > invitationRevocation);
  assert.match(revokeMethod, /WHERE tenant_id = \? AND customer_id = \? AND consumed_at IS NULL AND revoked_at IS NULL/);
  assert.match(revokeMethod, /@Transactional/);
});

test('customer portal booking history has a matching tenant-scoped ordered index', () => {
  assert.match(bookingHistoryIndex, /DROP INDEX IF EXISTS idx_bookings_tenant_customer/);
  assert.match(bookingHistoryIndex, /CREATE INDEX idx_bookings_tenant_customer_recent\s+ON bookings\(tenant_id, customer_id, starts_at DESC, id DESC\)/);
  assert.match(controller, /WHERE b\.tenant_id = \? AND b\.customer_id = \?[\s\S]*?ORDER BY b\.starts_at DESC, b\.id DESC LIMIT 100/);
});

test('customer portal localizes credit events and shows complete appointment times', () => {
  assert.match(page, /const creditTypeLabel = \(type: string\) =>/);
  assert.match(page, /GRANT: t\("Crédito concedido", "Credit granted"\)/);
  assert.match(page, /REDEEM: t\("Crédito utilizado", "Credit used"\)/);
  assert.match(page, /RESTORE: t\("Crédito restaurado", "Credit restored"\)/);
  assert.match(page, /formatDate\(booking\.startsAt\)/);
  assert.match(page, /formatDate\(booking\.endsAt\)/);
  assert.match(page, /PENDING: t\("Pendente", "Pending"\)/);
});

test('customer portal endpoints use atomic hashed fixed-window rate limits', () => {
  assert.match(portalRateLimits, /CREATE TABLE customer_portal_rate_limits/);
  assert.match(portalRateLimits, /bucket_key BYTEA NOT NULL/);
  assert.match(portalRateLimits, /PRIMARY KEY \(action, bucket_key\)/);
  assert.match(portalRateLimits, /CREATE INDEX idx_customer_portal_rate_limits_window\s+ON customer_portal_rate_limits\(window_started_at\)/);
  assert.match(rateLimiter, /DELETE FROM customer_portal_rate_limits[\s\S]*?ORDER BY window_started_at[\s\S]*?LIMIT 100/);
  assert.match(rateLimiter, /Duration\.ofDays\(2\)/);
  assert.match(controller, /rateLimiter\.enforce\("portal-invite-actor", [\s\S]*?20, java\.time\.Duration\.ofHours\(1\)\)/);
  assert.match(controller, /rateLimiter\.enforce\("portal-invite-customer", [\s\S]*?3, java\.time\.Duration\.ofHours\(1\)\)/);
  assert.match(controller, /rateLimiter\.enforce\("portal-link-attempt", [\s\S]*?10, java\.time\.Duration\.ofMinutes\(15\)\)/);
  assert.match(rateLimiter, /sha256\(action \+ "\\n" \+ identity\)/);
  assert.match(rateLimiter, /ON CONFLICT \(action, bucket_key\) DO UPDATE SET/);
  assert.match(rateLimiter, /request_count < \?/);
  assert.match(rateLimiter, /HttpStatus\.TOO_MANY_REQUESTS/);
  assert.match(rateLimiter, /window_started_at < EXCLUDED\.window_started_at/);
  assert.match(rateLimiter, /Timestamp\.from\(windowStart\)/);
  assert.match(controller, /Timestamp\.from\(expiresAt\)/);
  assert.match(rateLimiter, /@Transactional\(propagation = Propagation\.REQUIRES_NEW\)/);
  const inviteMethod = controller.slice(
    controller.indexOf('public InvitationView invite('),
    controller.indexOf('@PostMapping("/api/portal/link")')
  );
  assert.ok(inviteMethod.indexOf("An active customer with an email address is required.") < inviteMethod.indexOf('rateLimiter.enforce("portal-invite-customer"'));
  const redeemMethod = controller.slice(
    controller.indexOf('public LinkedCustomerView redeem('),
    controller.indexOf('@DeleteMapping("/api/tenants/{tenantSlug}/customers/{customerId}/portal-identity")')
  );
  assert.ok(redeemMethod.indexOf('rateLimiter.enforce("portal-link-attempt"') < redeemMethod.indexOf("verifiedEmail(authentication)"));
});

test('staff portal invitation API and revocation helpers remain typed and never log secrets', () => {
  assert.ok(api.includes('export function createCustomerPortalInvitation'));
  assert.ok(api.includes('export function revokeCustomerPortalIdentity'));
  assert.match(api, /\/customers\/\$\{encodeURIComponent\(customerId\)\}\/portal-invitation/);
  assert.match(api, /\/customers\/\$\{encodeURIComponent\(customerId\)\}\/portal-identity/);
  assert.doesNotMatch(authGate, /console\.(log|info|debug).*portalInvitation/);
  assert.doesNotMatch(page, /console\.(log|info|debug).*portalInvitation/);
});

test('customer payment history is derived from verified portal identity and tenant scope', () => {
  assert.ok(controller.includes('@GetMapping("/api/portal/{tenantSlug}/payments")'));
  assert.match(controller, /@GetMapping\("\/api\/portal\/\{tenantSlug\}\/payments"\)[\s\S]*?me\(tenantSlug\)[\s\S]*?WHERE tenant_id = \? AND customer_id = \?[\s\S]*?LIMIT 100/);
  assert.match(controller, /record PortalPaymentCharge\(/);
  assert.doesNotMatch(controller.slice(controller.indexOf('@GetMapping("/api/portal/{tenantSlug}/payments")')), /checkout_url/);
});

test('portal charge history is typed, server-backed and communicates its manual settlement limitations', () => {
  assert.ok(api.includes('export function listCustomerPortalPayments'));
  assert.ok(api.includes('CustomerPortalPayment'));
  assert.ok(page.includes('listCustomerPortalPayments(tenantSlug, options)'));
  assert.ok(page.includes('Charges and payments'));
  assert.ok(page.includes('Online payments are not available in this portal yet'));
  assert.ok(page.includes('payments recorded manually by the business'));
  assert.doesNotMatch(page, /localStorage|DEMO-|mock/i);
});


test('customer portal never fabricates cancellation, makeup credits or confirmed replacement bookings in client state', () => {
  const dashboard = readFileSync(new URL('../src/CustomerDashboardPage.tsx', import.meta.url), 'utf8');
  const makeupModal = readFileSync(new URL('../src/components/GuidedMakeupBookingModal.tsx', import.meta.url), 'utf8');

  assert.match(dashboard, /cancellation from the portal is not available yet/i);
  assert.doesNotMatch(dashboard, /const newCreditEntry = \{/);
  assert.doesNotMatch(dashboard, /balance: credits\.balance \+ 1/);
  assert.match(makeupModal, /PENDING[\s\S]*?Do not debit credits/);
  assert.match(makeupModal, /onSuccess\(booking, currentCreditBalance\)/);
  assert.match(makeupModal, /Your request was received and is awaiting business confirmation/);
  assert.match(makeupModal, /confirmedBooking\?\.status === "CONFIRMED"/);
  assert.doesNotMatch(makeupModal, /currentCreditBalance - 1/);
});


test('customer portal booking requests are idempotent across retries and reject key reuse with a different payload', () => {
  const controller = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/customer/CustomerPortalController.java', import.meta.url), 'utf8');
  const dashboard = readFileSync(new URL('../src/CustomerDashboardPage.tsx', import.meta.url), 'utf8');
  const makeupModal = readFileSync(new URL('../src/components/GuidedMakeupBookingModal.tsx', import.meta.url), 'utf8');
  const api = readFileSync(new URL('../src/lib/api.ts', import.meta.url), 'utf8');

  assert.match(controller, /idempotency_key\)\s+VALUES[\s\S]*?ON CONFLICT \(tenant_id, idempotency_key\) DO NOTHING/);
  assert.match(controller, /A chave de idempotência já foi utilizada para outra solicitação/);
  assert.match(controller, /req\.idempotencyKey\(\)\.trim\(\)/);
  assert.match(controller, /SELECT id FROM customers[\s\S]*?FOR UPDATE/);
  assert.match(controller, /ON CONFLICT \(tenant_id, idempotency_key\) DO NOTHING/);
  assert.match(dashboard, /bookingIdempotency\.current\.key/);
  assert.match(makeupModal, /bookingIdempotency\.current\.key/);
  assert.match(api, /idempotencyKey: string/);
});
