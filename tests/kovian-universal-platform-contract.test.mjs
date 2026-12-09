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

test('universal resource API is tenant-scoped and supports safe resource assignment', () => {
  const migration = readFileSync(resolve(root, 'apps/api/src/main/resources/db/migration/V14__universal_resources_availability_and_public_booking.sql'), 'utf8');
  const controller = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/scheduling/SchedulableResourceController.java'), 'utf8');
  assert.match(migration, /CREATE TABLE schedulable_resources/);
  assert.match(migration, /CREATE TABLE booking_resource_assignments/);
  assert.match(migration, /ALTER TABLE bookings ADD CONSTRAINT uq_bookings_tenant_id_id UNIQUE/);
  assert.match(migration, /FOREIGN KEY \(tenant_id, resource_id\)/);
  assert.match(controller, /resolveActiveMembership/);
  assert.match(controller, /FOR UPDATE/);
  assert.match(controller, /b\.starts_at < \? AND b\.ends_at > \?/);
  assert.match(controller, /BOOKING_RESOURCES_ASSIGNED/);
  assert.match(controller, /BOOKING_RESOURCES_CLEARED/);
});

test('CRM retention insights disclose methodology and never send campaigns', () => {
  const controller = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/crm/RetentionInsightsController.java'), 'utf8');
  assert.match(controller, /resolveActiveMembership/);
  assert.match(controller, /NO_COMPLETED_VISIT_RECORDED/);
  assert.match(controller, /absence of a booking is not proof of churn/);
  assert.match(controller, /No campaign or customer contact is triggered/);
  assert.match(controller, /inactiveDays < 14/);
});

test('authenticated workspace exposes resources in Agenda and retention in CRM without a separate AI menu', () => {
  const ui = readFileSync(resolve(root, 'src/AuthGate.tsx'), 'utf8');
  const apiClient = readFileSync(resolve(root, 'src/lib/api.ts'), 'utf8');
  assert.ok(ui.includes('data-module="agenda"'));
  assert.ok(ui.includes('Recursos associados aos agendamentos'));
  const students = readFileSync(resolve(root, 'src/components/StudentDirectoryPanel.tsx'), 'utf8');
  assert.ok(students.includes('data-module="customers"'));
  assert.match(students, /Destaques do mês/);
  assert.match(students, /Em atenção/);
  assert.match(students, /retentionInsights\?\.candidates/);
  assert.match(students, /Nenhuma campanha foi enviada/);
  assert.match(apiClient, /tenantPath\(tenantSlug, "\/resources"\)/);
  assert.match(apiClient, /tenantPath\(tenantSlug, "\/crm\/retention"\)/);
  assert.match(apiClient, /assignSchedulableResourcesToBooking/);
  assert.match(apiClient, /clearBookingResourceAssignments/);
  assert.match(ui, /Remover recursos/);
  assert.match(ui, /Salvar recursos/);
  assert.doesNotMatch(ui, /Kovi AI<\/button>/);
});

test('release gates include security, concurrency and operational readiness', () => {
  for (const gate of ['tenant-isolation-tests', 'concurrent-booking-conflict-tests', 'finance-idempotency-and-reconciliation-tests', 'custom-domain-verification-tests', 'ai-permission-and-prompt-injection-tests', 'browser-qa', 'backup-restore-validation']) {
    assert.ok(contract.releaseGates.includes(gate), `missing release gate: ${gate}`);
  }
});

test('weekly hours and date exceptions are tenant-scoped, audited and role-protected', () => {
  const migration = readFileSync(resolve(root, 'apps/api/src/main/resources/db/migration/V14__universal_resources_availability_and_public_booking.sql'), 'utf8');
  const controller = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/scheduling/TenantAvailabilityController.java'), 'utf8');
  const client = readFileSync(resolve(root, 'src/lib/api.ts'), 'utf8');
  assert.match(migration, /CREATE TABLE tenant_business_hours/);
  assert.match(migration, /CREATE TABLE tenant_calendar_exceptions/);
  assert.ok(migration.includes('PRIMARY KEY (tenant_id, weekday)'));
  assert.ok(migration.includes('UNIQUE (tenant_id, exception_date)'));
  assert.match(controller, /resolveActiveMembership/);
  assert.ok(controller.includes('Set.of("OWNER", "ADMIN", "MANAGER")'));
  assert.match(controller, /TENANT_BUSINESS_HOURS_UPDATED/);
  assert.match(controller, /TENANT_CALENDAR_EXCEPTION_UPDATED/);
  assert.match(client, /listBusinessHours/);
  assert.match(client, /replaceBusinessHours/);
  assert.match(client, /upsertCalendarException/);
});

test('enterprise finance uses a tenant-scoped double-entry ledger with idempotency and role controls', () => {
  const migration = readFileSync(resolve(root, 'apps/api/src/main/resources/db/migration/V13__enterprise_finance_ledger_and_documents.sql'), 'utf8');
  const controller = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/finance/EnterpriseFinanceController.java'), 'utf8');
  const client = readFileSync(resolve(root, 'src/lib/api.ts'), 'utf8');
  assert.match(migration, /CREATE TABLE finance_accounts/);
  assert.match(migration, /CREATE TABLE finance_journals/);
  assert.match(migration, /CREATE TABLE finance_journal_lines/);
  assert.ok(migration.includes('NUMERIC(19,4)'));
  assert.ok(migration.includes('UNIQUE (tenant_id, idempotency_key)'));
  assert.ok(controller.includes('debits.compareTo(credits) != 0'));
  assert.ok(controller.includes('ON CONFLICT (tenant_id, idempotency_key) DO NOTHING'));
  assert.match(controller, /resolveActiveMembership/);
  assert.match(controller, /FINANCE_JOURNAL_POSTED/);
  assert.match(client, /postFinanceJournal/);
  assert.match(client, /listFinanceAccounts/);
});

test('booking creation enforces configured tenant opening hours and date exceptions', () => {
  const booking = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/booking/BookingController.java'), 'utf8');
  assert.ok(booking.includes('validateTenantBusinessHours(tenant.tenantId(), request.startsAt(), request.endsAt())'));
  assert.ok(booking.includes('FROM tenant_business_hours WHERE tenant_id = ? AND weekday = ?'));
  assert.ok(booking.includes('FROM tenant_calendar_exceptions'));
  assert.ok(booking.includes("Booking is outside the tenant's configured opening hours"));
});

test('resource assignments apply configured buffers without blocking independent professionals', () => {
  const resources = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/scheduling/SchedulableResourceController.java'), 'utf8');
  assert.ok(resources.includes('SELECT buffer_minutes FROM tenant_business_hours'));
  assert.ok(resources.includes('booking.startsAt().minusMinutes(bufferMinutes)'));
  assert.ok(resources.includes('booking.endsAt().plusMinutes(bufferMinutes)'));
  assert.ok(resources.includes('a.resource_id = ?'));
});

test('availability slot search is tenant-scoped and respects service duration and resource conflicts', () => {
  const controller = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/scheduling/TenantAvailabilityController.java'), 'utf8');
  const client = readFileSync(resolve(root, 'src/lib/api.ts'), 'utf8');
  assert.ok(controller.includes('@GetMapping("/slots")'));
  assert.ok(controller.includes('FROM services WHERE tenant_id = ? AND id = ? AND active = TRUE'));
  assert.ok(controller.includes('FROM tenant_calendar_exceptions WHERE tenant_id = ? AND exception_date = ?'));
  assert.ok(controller.includes('FROM booking_resource_assignments a JOIN bookings b'));
  assert.ok(controller.includes("r.resource_type = 'PROFESSIONAL'"));
  assert.ok(controller.includes('resourceAvailable = !freeProfessionals.isEmpty()'));
  assert.ok(controller.includes('resolvedResourceId = freeProfessionals.get(0)'));
  assert.ok(client.includes('export function getAvailableSlots'));
  const gate = readFileSync(resolve(root, 'src/AuthGate.tsx'), 'utf8');
  assert.ok(gate.includes('Usar este'));
  assert.ok(gate.includes('startsAt: localInput, serviceId: slotSearch.serviceId || old.serviceId'));
});

test('tenant timezone is persisted, role-guarded and used by scheduling', () => {
  const migration = readFileSync(resolve(root, 'apps/api/src/main/resources/db/migration/V14__universal_resources_availability_and_public_booking.sql'), 'utf8');
  const availability = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/scheduling/TenantAvailabilityController.java'), 'utf8');
  const booking = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/booking/BookingController.java'), 'utf8');
  const client = readFileSync(resolve(root, 'src/lib/api.ts'), 'utf8');
  assert.ok(migration.includes('tenant_timezone_settings'));
  assert.ok(availability.includes('@GetMapping("/timezone")'));
  assert.ok(availability.includes('@PutMapping("/timezone")'));
  assert.ok(availability.includes('ZoneId.of(request.timezoneId().trim())'));
  assert.ok(booking.includes('atZoneSameInstant(tenantZone)'));
  assert.ok(client.includes('export function setTenantTimezone'));
});

test('finance correction creates an auditable opposite journal and preserves both entries in balances', () => {
  const migration = readFileSync(resolve(root, 'apps/api/src/main/resources/db/migration/V13__enterprise_finance_ledger_and_documents.sql'), 'utf8');
  const finance = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/finance/EnterpriseFinanceController.java'), 'utf8');
  const client = readFileSync(resolve(root, 'src/lib/api.ts'), 'utf8');
  const gate = readFileSync(resolve(root, 'src/AuthGate.tsx'), 'utf8');
  assert.ok(migration.includes('PRIMARY KEY (tenant_id, original_journal_id)'));
  assert.ok(finance.includes('@PostMapping("/journals/{journalId}/reverse")'));
  assert.ok(finance.includes('FINANCE_JOURNAL_REVERSED'));
  assert.ok(finance.includes("j.status IN ('POSTED','REVERSED')"));
  assert.ok(client.includes('export function reverseFinanceJournal'));
  assert.ok(gate.includes('Confirmar entrada inversa'));
});

test('booking form sends selected resources with creation and validates professional capacity', () => {
  const gate = readFileSync(resolve(root, 'src/AuthGate.tsx'), 'utf8');
  assert.ok(gate.includes('resourceIds: selectedResourceIds'));
  assert.ok(gate.includes('const activeProfessionalExists'));
  assert.ok(gate.includes('selectedSlotResourceId'));
  assert.ok(gate.includes('activeProfessionalExists'));
});

test('booking creation atomically reserves a selected professional resource', () => {
  const booking = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/booking/BookingController.java'), 'utf8');
  const client = readFileSync(resolve(root, 'src/lib/api.ts'), 'utf8');
  const gate = readFileSync(resolve(root, 'src/AuthGate.tsx'), 'utf8');
  assert.ok(booking.includes('request.resourceIds()'));
  assert.ok(booking.includes('FOR UPDATE'));
  assert.ok(booking.includes('INSERT INTO booking_resource_assignments (tenant_id, booking_id, resource_id)'));
  assert.ok(booking.includes('Select a professional resource before confirming this booking'));
  assert.ok(client.includes('resourceIds?: string[] | null'));
  assert.ok(gate.includes('resourceIds: selectedResourceIds'));
});

test('booking creation validates server-side service duration and rejects elapsed starts', () => {
  const booking = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/booking/BookingController.java'), 'utf8');
  assert.ok(booking.includes('Booking start must be in the future'));
  assert.ok(booking.includes('Booking duration must match the active service duration'));
  assert.ok(booking.includes('request.startsAt().plusMinutes(serviceDurations.get(0))'));
});

test('finance journal detail endpoint exposes tenant-scoped immutable lines and reversal relationships', () => {
  const finance = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/finance/EnterpriseFinanceController.java'), 'utf8');
  const client = readFileSync(resolve(root, 'src/lib/api.ts'), 'utf8');
  const gate = readFileSync(resolve(root, 'src/AuthGate.tsx'), 'utf8');
  assert.ok(finance.includes('@GetMapping("/journals/{journalId}")'));
  assert.ok(finance.includes('WHERE tenant_id = ? AND id = ?'));
  assert.ok(finance.includes('record JournalDetailView'));
  assert.ok(finance.includes('record JournalLineDetailView'));
  assert.ok(client.includes('getFinanceJournalDetails'));
  assert.ok(gate.includes('Ver partidas'));
  assert.ok(gate.includes('reversedByJournalId'));
});

test('finance trial balance is tenant-scoped, currency-separated and derived from posted ledger lines', () => {
  const finance = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/finance/EnterpriseFinanceController.java'), 'utf8');
  const client = readFileSync(resolve(root, 'src/lib/api.ts'), 'utf8');
  const gate = readFileSync(resolve(root, 'src/AuthGate.tsx'), 'utf8');
  assert.ok(finance.includes('@GetMapping("/reports/trial-balance")'));
  assert.ok(finance.includes('WHERE a.tenant_id = ?'));
  assert.ok(finance.includes("j.status IN ('POSTED','REVERSED')"));
  assert.ok(finance.includes('CurrencyTrialBalanceView'));
  assert.ok(client.includes('getFinanceTrialBalance'));
  assert.ok(gate.includes('Balancete do livro-razão'));
});

test('booking idempotency compares the complete requested resource set on every replay', () => {
  const booking = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/booking/BookingController.java'), 'utf8');
  assert.ok(booking.includes('if (same) {'));
  assert.ok(booking.includes('request.resourceIds() == null ? List.<UUID>of() : request.resourceIds()'));
  assert.ok(booking.includes('SELECT resource_id::text FROM booking_resource_assignments'));
  assert.ok(booking.includes('same = expected.equals(actual)'));
});

test('API readiness probes database connectivity without exposing infrastructure errors', () => {
  const readiness = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/health/ReadinessController.java'), 'utf8');
  const security = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java'), 'utf8');
  assert.ok(readiness.includes('@GetMapping("/ready")'));
  assert.ok(readiness.includes('jdbc.queryForObject("SELECT 1", Integer.class)'));
  assert.ok(readiness.includes('HttpStatus.SERVICE_UNAVAILABLE'));
  assert.ok(!readiness.includes('exception.getMessage()'));
  assert.ok(security.includes('"/api/health/ready"'));
});

test('finance exports real journal headers and currency-separated trial balance totals', () => {
  const gate = readFileSync(resolve(root, 'src/AuthGate.tsx'), 'utf8');
  assert.ok(gate.includes('kovian-balancete-moedas'));
  assert.ok(gate.includes('kovian-lancamentos'));
  assert.ok(gate.includes('financeTrialBalance.currencyTotals.map(total=>[total.currency,total.totalDebits,total.totalCredits,total.difference])'));
  assert.ok(gate.includes('financeJournals.map(journal=>[journal.occurredAt,journal.description,journal.currency,journal.status,journal.idempotencyKey,journal.id])'));
});

test('receivables and payables expose idempotent document creation and partial settlement without claiming bank execution', () => {
  const finance = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/finance/FinanceDocumentController.java'), 'utf8');
  const migration = readFileSync(resolve(root, 'apps/api/src/main/resources/db/migration/V13__enterprise_finance_ledger_and_documents.sql'), 'utf8');
  const client = readFileSync(resolve(root, 'src/lib/api.ts'), 'utf8');
  const gate = readFileSync(resolve(root, 'src/AuthGate.tsx'), 'utf8');
  assert.ok(finance.includes('@PostMapping("/{documentId}/settlements")'));
  assert.ok(finance.includes('FOR UPDATE'));
  assert.ok(finance.includes('Settlement exceeds the outstanding document amount'));
  assert.ok(finance.includes('@PostMapping("/{documentId}/void")'));
  assert.ok(finance.includes('A document with settlements cannot be voided'));
  assert.ok(client.includes('voidFinanceDocument'));
  assert.ok(gate.includes('Cancelar e estornar'));
  assert.ok(migration.includes('UNIQUE (tenant_id, idempotency_key)'));
  assert.ok(client.includes('createFinanceDocument'));
  assert.ok(client.includes('settleFinanceDocument'));
  assert.ok(gate.includes('Registrar baixa parcial ou total'));
  assert.ok(gate.includes('financeSettlementIdempotencyKey'));
  assert.ok(gate.includes('Não confirma movimento bancário externo'));
});

test('unexpected API failures return a stable generic error without echoing exception details', () => {
  const handler = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/errors/ApiExceptionHandler.java'), 'utf8');
  const tests = readFileSync(resolve(root, 'apps/api/src/test/java/com/kovian/api/errors/ApiExceptionHandlerTest.java'), 'utf8');
  assert.ok(handler.includes('@ExceptionHandler(Exception.class)'));
  assert.ok(handler.includes('The Kovian service could not complete the request.'));
  assert.ok(handler.includes('exceptionType={}'));
  assert.ok(!handler.includes('exception.getMessage()'));
  assert.ok(tests.includes('unexpectedErrorsReturnGenericMessageAndSafeRequestId'));
});

test('API container is non-root and health-checks database readiness with bounded JVM memory failure behavior', () => {
  const dockerfile = readFileSync(resolve(root, 'apps/api/Dockerfile'), 'utf8');
  assert.match(dockerfile, /USER 10001/);
  assert.match(dockerfile, /HEALTHCHECK .*api\/health\/ready/);
  assert.match(dockerfile, /--no-install-recommends curl/);
  assert.match(dockerfile, /-XX:\+ExitOnOutOfMemoryError/);
});

test('public booking backend requires opt-in, expiring holds, hashed tokens and throttling', () => {
  const migration = readFileSync(resolve(root, 'apps/api/src/main/resources/db/migration/V14__universal_resources_availability_and_public_booking.sql'), 'utf8');
  const controller = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/booking/PublicBookingController.java'), 'utf8');
  const security = readFileSync(resolve(root, 'apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java'), 'utf8');
  assert.match(migration, /enabled BOOLEAN NOT NULL DEFAULT FALSE/);
  assert.match(migration, /CREATE TABLE public_booking_holds/);
  assert.match(migration, /token_hash CHAR\(64\)/);
  assert.match(migration, /CREATE TABLE public_booking_rate_limits/);
  assert.match(controller, /@Transactional/);
  assert.match(controller, /sha256\(token\)/);
  assert.match(controller, /expires_at > now\(\)/);
  assert.match(controller, /TOO_MANY_REQUESTS/);
  assert.match(controller, /cancelHold/);
  assert.match(controller, /CANCELLED/);
  assert.match(security, /requestMatchers\("\/api\/public\/booking\/\*\*"\)\.denyAll\(\)/);
  assert.doesNotMatch(security, /"\/api\/public\/booking\/\*\*"\)\.permitAll/);
});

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

test('public booking expiry cleanup is scheduled and preserves booking audit history', () => {
  const app = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/KovianApiApplication.java', import.meta.url), 'utf8');
  const maintenance = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/booking/PublicBookingMaintenance.java', import.meta.url), 'utf8');
  const unitTest = readFileSync(new URL('../apps/api/src/test/java/com/kovian/api/booking/PublicBookingMaintenanceTest.java', import.meta.url), 'utf8');
  assert.match(app, /@EnableScheduling/);
  assert.match(maintenance, /@Scheduled\(fixedDelayString = "\$\{kovian\.public-booking\.cleanup-interval-ms:60000\}"/);
  assert.match(maintenance, /status = 'EXPIRED'.*expires_at <= now\(\)/);
  assert.match(maintenance, /DELETE FROM public_booking_rate_limits WHERE window_started_at < now\(\) - interval '1 day'/);
  const expiryIndex = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V14__universal_resources_availability_and_public_booking.sql', import.meta.url), 'utf8');
  assert.match(expiryIndex, /CREATE INDEX idx_public_booking_rate_limits_window_started/);
  assert.match(expiryIndex, /ON public_booking_rate_limits\(window_started_at\)/);
  assert.doesNotMatch(maintenance, /DELETE FROM public_booking_holds/);
  assert.match(unitTest, /expiresStaleHoldsAndRemovesOldRateLimitMetadataWithoutDeletingBookingHistory/);
});