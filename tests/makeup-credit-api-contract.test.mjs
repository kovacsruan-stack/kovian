import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

const migration = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V5__customer_makeup_credit_ledger.sql', import.meta.url), 'utf8');
const migrationV6 = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V6__makeup_credit_booking_reservations.sql', import.meta.url), 'utf8');
const controller = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/booking/MakeupCreditController.java', import.meta.url), 'utf8');
const unitTest = readFileSync(new URL('../apps/api/src/test/java/com/kovian/api/booking/MakeupCreditControllerTest.java', import.meta.url), 'utf8');
const client = readFileSync(new URL('../src/lib/api.ts', import.meta.url), 'utf8');
const panel = readFileSync(new URL('../src/MakeupCreditsPanel.tsx', import.meta.url), 'utf8');
const authGate = readFileSync(new URL('../src/AuthGate.tsx', import.meta.url), 'utf8');

test('make-up credits are an immutable tenant-scoped service ledger, not financial money', () => {
  assert.match(migration, /CREATE TABLE customer_makeup_credit_entries/);
  assert.match(migration, /FOREIGN KEY \(tenant_id, customer_id\)/);
  assert.match(migration, /FOREIGN KEY \(tenant_id, actor_membership_id\)/);
  assert.match(migration, /UNIQUE \(tenant_id, idempotency_key\)/);
  assert.match(migration, /uq_makeup_credit_booking_redemption/);
  assert.match(migration, /never affect the financial ledger/);
  assert.match(controller, /resolveActiveMembership/);
  assert.match(controller, /SUM\(direction::bigint \* quantity\)/);
  assert.match(controller, /FOR UPDATE/);
  assert.match(controller, /no make-up credits available/);
  assert.match(controller, /ON CONFLICT \(tenant_id, idempotency_key\) DO NOTHING/);
  assert.match(controller, /This booking already has a make-up credit redemption/);
  assert.match(controller, /status = 'CONFIRMED'/);
  assert.ok(controller.includes('@PostMapping("/restores")'));
  assert.match(controller, /status = 'CANCELLED'/);
  assert.match(controller, /sameRestoration/);
  assert.match(migrationV6, /chk_makeup_credit_restore_has_booking/);
  assert.match(migrationV6, /uq_makeup_credit_booking_restore/);
  assert.match(migrationV6, /status IS DISTINCT FROM 'CONFIRMED'/);
  assert.match(migrationV6, /starts_at > now\(\)/);
  assert.match(migrationV6, /chk_makeup_credit_booking_event_quantity/);
  assert.match(migrationV6, /status IS DISTINCT FROM 'CANCELLED'/);
  assert.match(controller, /A make-up credit can only be redeemed for a future confirmed booking of this customer/);
});

test('typed client validates and exposes tenant-scoped credit ledger, grant and redemption calls', () => {
  assert.match(client, /export function listMakeupCredits/);
  assert.match(client, /export function grantMakeupCredits/);
  assert.match(client, /export function redeemMakeupCredit/);
  assert.match(client, /export function restoreMakeupCredit/);
  assert.match(client, /Invalid make-up credit pagination/);
  assert.match(client, /Invalid make-up credit grant/);
  assert.match(client, /Invalid make-up credit redemption/);
  assert.match(client, /Invalid make-up credit restoration/);
});

test('authorization and pagination boundaries have executable API unit tests', () => {
  assert.match(unitTest, /unauthenticatedRequestFailsClosedBeforeTenantResolution/);
  assert.match(unitTest, /viewerCannotGrantCredits/);
  assert.match(unitTest, /viewerCannotRestoreCredits/);
  assert.match(unitTest, /ledgerPaginationIsBoundedBeforeDatabaseRead/);
});


test('make-up credits are connected to the authenticated workspace UI without demo fallback', () => {
  assert.match(panel, /listMakeupCredits\(tenantSlug, id, apiOptions/);
  assert.match(panel, /grantMakeupCredits\(tenantSlug, customerId/);
  assert.match(panel, /redeemMakeupCredit\(tenantSlug, customerId/);
  assert.match(panel, /status: "CONFIRMED"/);
  assert.match(panel, /Date.parse\(booking.startsAt\) > Date.now\(\)/);
  assert.match(panel, /restoreMakeupCredit\(tenantSlug, customerId/);
  assert.match(panel, /restorableBookings/);
  assert.match(panel, /Motivo da devolução/);
  assert.match(panel, /role !== "VIEWER"/);
  assert.match(panel, /keyFor\("grant"/);
  assert.match(panel, /keyFor\("redeem"/);
  assert.match(panel, /keyFor\("restore"/);
  assert.match(panel, /cancelamentos exigem decisão manual/);
  assert.match(authGate, /<MakeupCreditsPanel tenantSlug=\{selected\.tenantSlug\}/);
});


test('confirmed replacement booking reserves one credit and cancelled booking can be restored once', () => {
  assert.match(controller, /A make-up credit can only be redeemed for a future confirmed booking/);
  assert.match(controller, /starts_at > now\(\)/);
  assert.match(controller, /A credit can only be restored for a cancelled booking/);
  assert.match(migrationV6, /entry_type = 'RESTORE'/);
  assert.match(migrationV6, /entry_type = 'REDEMPTION'/);
  assert.match(panel, /Aula confirmada para usar um crédito/);
  assert.match(panel, /Aula cancelada com crédito usado/);
});


test('make-up credit UI exposes a selected-customer operational summary and filterable ledger history', () => {
  assert.match(panel, /const ledgerMetrics = useMemo/);
  assert.match(panel, /entry\.entryType === "GRANT"/);
  assert.match(panel, /entry\.entryType === "REDEMPTION"/);
  assert.match(panel, /entry\.entryType === "RESTORE"/);
  assert.match(panel, /entry\.entryType === "EXPIRY"/);
  assert.match(panel, /makeup-credit-metrics/);
  assert.match(panel, /makeup-credit-history-toolbar/);
  assert.match(panel, /visibleEntries\.map/);
  assert.match(panel, /ledger\.entries\.length >= ledger\.limit/);
  assert.match(panel, /role="alert" aria-live="assertive"/);
});
