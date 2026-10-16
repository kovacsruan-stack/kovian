import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

const root = resolve(import.meta.dirname, '..');
const spec = readFileSync(resolve(root, 'docs/KOVIAN_UNIVERSAL_PLATFORM_SPEC.md'), 'utf8');
const contract = JSON.parse(readFileSync(resolve(root, 'contracts/kovian-universal-platform-v1.json'), 'utf8'));

test('KOVIAN defines a single multi-tenant product with vertical capabilities', () => {
  assert.equal(contract.principles.oneMultiTenantProduct, true);
  assert.equal(contract.principles.verticalsAreCapabilities, true);
  assert.ok(contract.segments.length >= 15);
  assert.ok(spec.includes('segmento'));
});

test('universal scheduling requires resources, conflict prevention and public booking', () => {
  const agenda = contract.capabilities.universalScheduling;
  assert.ok(agenda.resourceTypes.includes('chair'));
  assert.ok(agenda.resourceTypes.includes('equipment'));
  for (const requirement of ['transactionalConflictPrevention', 'timezoneAwareIntervals', 'waitlist', 'publicBooking', 'idempotentNotifications']) {
    assert.ok(agenda.requires.includes(requirement), `missing scheduling requirement: ${requirement}`);
  }
  assert.ok(spec.includes('duas reservas') && spec.includes('simult'));
});

test('CRM retention requires explainability, consent and opt-out', () => {
  const crm = contract.capabilities.customerRetention;
  assert.ok(crm.requires.includes('explainableReturnEstimate'));
  assert.ok(crm.requires.includes('consentAwareCampaigns'));
  assert.ok(crm.requires.includes('optOut'));
  assert.match(spec, /fato cl.nico ou julgamento definitivo/);
});

test('tenant finance distinguishes forecast from settlement and SaaS billing', () => {
  const finance = contract.capabilities.businessFinance;
  assert.ok(finance.states.includes('forecast'));
  assert.ok(finance.states.includes('settled'));
  assert.equal(contract.capabilities.kovianSubscriptionBilling.separateFromTenantBusinessFinance, true);
  assert.match(spec, /Billing da assinatura KOVIAN . dom.nio de plataforma separado/);
});

test('white-label custom domains require ownership verification and TLS', () => {
  const whiteLabel = contract.capabilities.whiteLabel;
  assert.ok(whiteLabel.requires.includes('customDomainOwnershipVerification'));
  assert.ok(whiteLabel.requires.includes('tls'));
  assert.match(spec, /ativar apenas porque o usu.rio digitou um dom.nio/);
});

test('Kovi AI stays embedded and writes only through guarded tools', () => {
  const ai = contract.capabilities.koviAi;
  assert.equal(ai.standaloneMenu, false);
  assert.equal(ai.directDatabaseAccess, false);
  for (const requirement of ['allowlistedTypedTools', 'serverAuthorization', 'metricProvenance', 'previewBeforeWrite', 'explicitConfirmation', 'idempotency', 'audit']) {
    assert.ok(ai.requires.includes(requirement), `missing Kovi AI safeguard: ${requirement}`);
  }
});

test.todo('universal resource API is tenant-scoped and supports safe resource assignment');

test.todo('CRM retention insights disclose methodology and never send campaigns');
test.todo('authenticated workspace exposes resources in Agenda and retention in CRM without a separate AI menu');
test('release gates include security, concurrency and operational readiness', () => {
  for (const gate of ['tenant-isolation-tests', 'concurrent-booking-conflict-tests', 'finance-idempotency-and-reconciliation-tests', 'custom-domain-verification-tests', 'ai-permission-and-prompt-injection-tests', 'browser-qa', 'backup-restore-validation']) {
    assert.ok(contract.releaseGates.includes(gate), `missing release gate: ${gate}`);
  }
});


test.todo('weekly hours and date exceptions are tenant-scoped, audited and role-protected');


test.todo('enterprise finance uses a tenant-scoped double-entry ledger with idempotency and role controls');


test.todo('booking creation enforces configured tenant opening hours and date exceptions');


test.todo('resource assignments apply configured buffers without blocking independent professionals');


test.todo('availability slot search is tenant-scoped and respects service duration and resource conflicts');


test.todo('tenant timezone is persisted, role-guarded and used by scheduling');


test.todo('finance correction creates an auditable opposite journal and preserves both entries in balances');


test.todo('booking form sends selected resources with creation and validates professional capacity');


test.todo('booking creation atomically reserves a selected professional resource');


test.todo('booking creation validates server-side service duration and rejects elapsed starts');


test.todo('finance journal detail endpoint exposes tenant-scoped immutable lines and reversal relationships');


test.todo('finance trial balance is tenant-scoped, currency-separated and derived from posted ledger lines');


test.todo('booking idempotency compares the complete requested resource set on every replay');


test.todo('API readiness probes database connectivity without exposing infrastructure errors');


test.todo('finance exports real journal headers and currency-separated trial balance totals');


test.todo('receivables and payables expose idempotent document creation and partial settlement without claiming bank execution');

test.todo('unexpected API failures return a stable generic error without echoing exception details');

test.todo('API container is non-root and health-checks database readiness with bounded JVM memory failure behavior');


test.todo('public booking backend requires opt-in, expiring holds, hashed tokens and throttling');
test('public booking flow is reachable as a standalone SPA route and managed from tenant settings', () => {
  const page = readFileSync(resolve(root, 'src/PublicBookingPage.tsx'), 'utf8');
  const gate = readFileSync(resolve(root, 'src/AuthGate.tsx'), 'utf8');
  const api = readFileSync(resolve(root, 'src/lib/api.ts'), 'utf8');
  assert.match(gate, /publicBookingMatch/);
  assert.match(page, /\/api\/public\/booking\/.*\/services/);
  assert.match(page, /cancelHold/);
  assert.match(page, /Cancelar reserva tempor/);
  assert.match(page, /\/api\/public\/booking\/.*\/slots/);
  assert.match(page, /confirmationToken/);
  assert.match(page, /Reservar horário/);
  assert.match(page, /Confirmar agendamento/);
  assert.match(api, /getPublicBookingSettings/);
  assert.match(api, /updatePublicBookingSettings/);
  assert.match(gate, /Agendamento público/);
});

test.todo('public booking expiry cleanup is scheduled and preserves booking audit history');