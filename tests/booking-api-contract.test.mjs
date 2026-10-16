import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const api = readFileSync(new URL("../src/lib/api.ts", import.meta.url), "utf8");
const controller = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/booking/BookingController.java", import.meta.url), "utf8");
const schema = readFileSync(new URL("../apps/api/src/main/resources/db/migration/V1__tenant_crm_scheduling_foundation.sql", import.meta.url), "utf8");

test("typed web API exposes booking list, create, status and summary operations", () => {
  assert.match(api, /function listBookings\(/);
  assert.match(api, /function createBooking\(/);
  assert.match(api, /function updateBookingStatus\(/);
  assert.match(api, /function getMonthlyBookingSummary\(/);
  assert.match(api, /tenantPath\(tenantSlug, "\/bookings"\)/);
  assert.match(api, /\/bookings\/\$\{encodeURIComponent\(bookingId\)\}\/status/);
  assert.match(api, /\/bookings\/monthly-summary/);
});

test("booking controller authorizes active workspace membership and scopes queries by tenant", () => {
  assert.match(controller, /resolveActiveMembership\(jwt, tenantSlug\)/);
  assert.match(controller, /WHERE b\.tenant_id = \?/);
  assert.match(controller, /membership\.tenantId\(\)/);
  assert.match(controller, /requireStaff\(membership\)/);
  assert.match(controller, /monthly-summary/);
  assert.match(controller, /completed_count/);
  assert.match(controller, /absent_count/);
});

test("booking creation validates active clients and services, overlap and idempotent retries", () => {
  assert.match(controller, /idempotency_key = \?/);
  assert.match(controller, /FOR UPDATE/);
  assert.match(controller, /starts_at < \? AND ends_at > \?/);
  assert.match(controller, /status = 'ACTIVE'/);
  assert.match(controller, /active = TRUE/);
  assert.match(controller, /Idempotency key was already used for a different booking/);
  assert.match(controller, /endsAt = input\.startsAt\(\)\.plusSeconds\(duration\.longValue\(\) \* 60L\)/);
});

test("booking client contract matches backend request fields", () => {
  assert.match(controller, /record CreateBookingRequest\([\s\S]*?UUID customerId, @NotNull UUID serviceId, @NotNull Instant startsAt,[\s\S]*?String idempotencyKey/);
  assert.match(api, /export type CreateBooking = \{[\s\S]*?customerId: string;[\s\S]*?serviceId: string;[\s\S]*?startsAt: string;[\s\S]*?idempotencyKey: string;/);
  assert.doesNotMatch(api.match(/export type CreateBooking = \{[\s\S]*?\};/)?.[0] ?? "", /endsAt|resourceIds/);
});

test("booking lifecycle schema has tenant-scoped foreign keys and unique idempotency", () => {
  assert.match(schema, /FOREIGN KEY \(tenant_id, customer_id\) REFERENCES customers\(tenant_id, id\)/);
  assert.match(schema, /FOREIGN KEY \(tenant_id, service_id\) REFERENCES services\(tenant_id, id\)/);
  assert.match(schema, /UNIQUE \(tenant_id, idempotency_key\)/);
});
