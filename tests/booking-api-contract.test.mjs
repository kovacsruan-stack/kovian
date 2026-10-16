import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const api = readFileSync(new URL("../src/lib/api.ts", import.meta.url), "utf8");
const controller = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/booking/BookingController.java", import.meta.url), "utf8");
const schema = readFileSync(new URL("../apps/api/src/main/resources/db/migration/V1__tenant_crm_scheduling_foundation.sql", import.meta.url), "utf8");

test("typed web API exposes tenant-scoped booking list, create, status and summary operations", () => {
  assert.match(api, /function listKovianBookings\(/);
  assert.match(api, /function createKovianBooking\(/);
  assert.match(api, /function updateKovianBookingStatus\(/);
  assert.match(api, /function getKovianMonthlyBookingSummary\(/);
  assert.match(api, /tenantPath\(tenantSlug, "\/bookings"\)/);
  assert.match(api, /\/bookings\/\$\{encodeURIComponent\(bookingId\)\}\/status/);
  assert.match(api, /\/bookings\/monthly-summary/);
});

test("booking controller resolves active membership and scopes reads and writes by tenant", () => {
  assert.match(controller, /resolveActiveMembership\(jwt, tenantSlug\)/);
  assert.match(controller, /WHERE b\.tenant_id = \?/);
  assert.match(controller, /membership\.tenantId\(\)/);
  assert.match(controller, /requireStaff\(membership\)/);
  assert.match(controller, /monthly-summary/);
  assert.match(controller, /Duration\.between\(start, end\)\.compareTo\(java\.time\.Duration\.ofDays\(32\)\) > 0/);
  assert.match(controller, /completed_count/);
  assert.match(controller, /absent_count/);
});

test("booking creation validates future starts, active customers/services, overlap and idempotent retries", () => {
  assert.match(controller, /idempotency_key = \?/);
  assert.match(controller, /FOR UPDATE/);
  assert.match(controller, /starts_at < \? AND ends_at > \?/);
  assert.match(controller, /status = 'ACTIVE'/);
  assert.match(controller, /active = TRUE/);
  assert.match(controller, /Idempotency key was already used for a different booking/);
  assert.match(controller, /endsAt = startsAt\.plusSeconds\(duration\.longValue\(\) \* 60L\)/);
  assert.match(controller, /Booking start must be in the future/);
});

test("web create request matches the backend DTO and keeps duration server-owned", () => {
  assert.match(controller, /record CreateBookingRequest\([\s\S]*?UUID customerId, @NotNull UUID serviceId, @NotNull Instant startsAt,[\s\S]*?String idempotencyKey/);
  assert.match(api, /export type CreateKovianBooking = \{[\s\S]*?customerId: string;[\s\S]*?serviceId: string;[\s\S]*?startsAt: string;[\s\S]*?idempotencyKey: string;/);
  const requestType = api.match(/export type CreateKovianBooking = \{[\s\S]*?\};/)?.[0] ?? "";
  assert.doesNotMatch(requestType, /endsAt|resourceIds/);
  assert.match(controller, /@Size\(min = 16, max = 160\).*?String idempotencyKey/);
  assert.match(controller, /Pattern\(regexp = "\[A-Za-z0-9_-\]\+"\)/);
  assert.match(controller, /truncatedTo\(ChronoUnit\.MICROS\)/);
  assert.match(controller, /equals\(startsAt\)/);
});

test("booking schema has tenant-scoped customer/service references and idempotency uniqueness", () => {
  assert.match(schema, /CREATE TABLE bookings/);
  assert.match(schema, /FOREIGN KEY \(tenant_id, customer_id\) REFERENCES customers\(tenant_id, id\)/);
  assert.match(schema, /FOREIGN KEY \(tenant_id, service_id\) REFERENCES services\(tenant_id, id\)/);
  assert.match(schema, /UNIQUE \(tenant_id, idempotency_key\)/);
  assert.match(schema, /CHECK \(ends_at > starts_at\)/);
});

test("Stripe checkout requires a stable idempotency key in the client and forwards it to Stripe", () => {
  const billing = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/billing/StripeBillingController.java", import.meta.url), "utf8");
  assert.match(api, /export function createStripeCheckout\(/);
  assert.match(api, /tenantPath\(tenantSlug, "\/billing\/checkout"\)/);
  assert.match(billing, /input\.idempotencyKey\(\)\.trim\(\)/);
  assert.match(billing, /h\.set\("Idempotency-Key", idempotencyKey\)/);
  assert.match(billing, /@PostMapping\("\/webhook"\)\s*@Transactional\s*public Map<String, String> webhook/);
  assert.match(billing, /id\.matches\("evt_\[A-Za-z0-9\]\+"/);
  assert.match(billing, /type\.matches\("\[a-z\]\[a-z0-9_\.\]\{0,119\}"\)/);
  assert.match(billing, /Invalid Stripe event identity/);
  assert.match(billing, /Math\.abs\(Instant\.now\(\)\.getEpochSecond\(\) - epoch\) > 300/);
  assert.match(billing, /WHERE stripe_subscription_id=\?\s*\"/);
  assert.match(billing, /WHERE stripe_customer_id=\? AND stripe_subscription_id IS NULL/);
  assert.doesNotMatch(billing, /WHERE stripe_subscription_id=\? OR stripe_customer_id=\?/);
  assert.match(billing, /@NotBlank @jakarta\.validation\.constraints\.Size\(min=16, max=255\)[\s\S]*?String idempotencyKey/);
});


test("tenant payment provider settings are tenant-scoped and never self-assert a connected provider", () => {
  const settingsController = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/billing/TenantPaymentSettingsController.java", import.meta.url), "utf8");
  const migration = readFileSync(new URL("../apps/api/src/main/resources/db/migration/V4__tenant_customer_payment_providers.sql", import.meta.url), "utf8");
  const providerDocs = readFileSync(new URL("../docs/PAYMENT_PROVIDERS.md", import.meta.url), "utf8");
  assert.match(api, /export function getTenantPaymentSettings\(/);
  assert.match(api, /export function updateTenantPaymentSettings\(/);
  assert.match(api, /tenantPath\(tenantSlug, "\/payment-settings"\)/);
  assert.match(settingsController, /resolveActiveMembership\(jwt, slug\)/);
  assert.match(settingsController, /requireAdmin\(membership\)/);
  assert.match(settingsController, /PENDING_ONBOARDING/);
  assert.match(settingsController, /String expectedCurrency = switch \(country\)/);
  assert.match(settingsController, /Currency must match the workspace country/);
  assert.match(settingsController, /case "BR" -> "BRL"/);
  assert.match(settingsController, /case "PT" -> "EUR"/);
  assert.match(settingsController, /case "US" -> "USD"/);
  assert.match(settingsController, /case "CA" -> "CAD"/);
  assert.match(settingsController, /charges_enabled=FALSE,recurring_enabled=FALSE,pix_enabled=FALSE,boleto_enabled=FALSE/);
  assert.doesNotMatch(settingsController, /@RequestParam[^\n]*providerAccountId/);
  const updateDto = settingsController.match(/record UpdatePaymentSettings\(([\s\S]*?)\)\s*\{\}/)?.[1] ?? "";
  assert.ok(updateDto, "payment settings request DTO must be present");
  assert.doesNotMatch(updateDto, /\bproviderAccountId\b/);
  assert.match(migration, /CREATE TABLE tenant_payment_settings/);
  assert.match(migration, /CHECK \(country_code IN \('BR','PT','US','CA'\)\)/);
  assert.match(migration, /country_code = 'BR' AND currency = 'BRL'/);
  assert.match(migration, /country_code = 'PT' AND currency = 'EUR'/);
  assert.match(migration, /country_code = 'US' AND currency = 'USD'/);
  assert.match(migration, /country_code = 'CA' AND currency = 'CAD'/);
  assert.match(migration, /CREATE TABLE customer_payment_charges/);
  assert.match(migration, /CREATE TABLE customer_recurring_subscriptions/);
  assert.match(migration, /CREATE TABLE tenant_payment_webhook_events/);
  assert.match(migration, /FOREIGN KEY \(tenant_id, customer_id\) REFERENCES customers\(tenant_id, id\)/);
  assert.match(providerDocs, /Two independent money flows/);
  assert.match(providerDocs, /Not yet implemented/);
});


test("payment-provider selection in demo is clearly local-only and does not claim connection", () => {
  const app = readFileSync(new URL("../src/App.tsx", import.meta.url), "utf8");
  assert.match(app, /PAYMENT PROVIDER SETTINGS — LOCAL DEMO ONLY/);
  assert.match(app, /kovian-demo-payment-provider/);
  assert.match(app, /Não habilita cobranças reais/);
  assert.match(app, /O provedor continua desconectado/);
  assert.match(app, /active === "Pagamentos"/);
});


test("booking idempotency normalizes timestamp precision and constrains request keys", () => {
  assert.match(controller, /truncatedTo\(ChronoUnit\.MICROS\)/);
  assert.match(controller, /equals\(startsAt\)/);
  assert.match(controller, /@Size\(min = 16, max = 160\)/);
  assert.match(controller, /Pattern\(regexp = "\[A-Za-z0-9_-\]\+"/);
});


test("resource assignment cannot be reported as booked before the backend persists it", () => {
  const typeStart = api.indexOf("export type CreateBooking = {");
  const typeEnd = api.indexOf("};", typeStart);
  const bookingType = typeStart >= 0 && typeEnd > typeStart ? api.slice(typeStart, typeEnd) : "";
  assert.ok(bookingType.includes("resourceIds?: string[]"));
  const createStart = api.indexOf("export function createBooking(");
  const createEnd = api.indexOf("\n}", createStart);
  const create = createStart >= 0 && createEnd > createStart ? api.slice(createStart, createEnd) : "";
  assert.ok(create.includes("if (input.resourceIds?.length)"));
  assert.ok(create.includes("throw new Error("));
  assert.ok(create.includes("body: request"));
  assert.ok(!create.includes("body: input"));
  const authGate = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
  const submitStart = authGate.indexOf("const submitBooking = async");
  const submitEnd = authGate.indexOf("const assignResourcesToBooking", submitStart);
  const submit = submitStart >= 0 && submitEnd > submitStart ? authGate.slice(submitStart, submitEnd) : "";
  assert.ok(!submit.includes("endsAt:"));
  assert.ok(!submit.includes("reservados atomicamente pela API"));
  assert.ok(!submit.includes("setBookingResourceAssignments"));
});
