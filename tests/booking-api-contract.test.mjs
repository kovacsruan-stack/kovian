import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const api = readFileSync(new URL("../src/lib/api.ts", import.meta.url), "utf8");
const controller = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/booking/BookingController.java", import.meta.url), "utf8");
const schema = readFileSync(new URL("../apps/api/src/main/resources/db/migration/V1__tenant_crm_scheduling_foundation.sql", import.meta.url), "utf8");

test("typed web API exposes tenant-scoped booking list, create and status operations", () => {
  assert.match(api, /function listKovianBookings\(/);
  assert.match(api, /function createKovianBooking\(/);
  assert.match(api, /function updateKovianBookingStatus\(/);\n  assert.match(api, /function getKovianMonthlyBookingSummary\(/);
  assert.match(api, /tenantPath\(tenantSlug, "\/bookings"\)/);
});

test("booking controller authorizes active workspace membership and scopes queries by tenant", () => {
  assert.match(controller, /resolveActiveMembership\(jwt, tenantSlug\)/);
  assert.match(controller, /WHERE b\.tenant_id = \?/);
  assert.match(controller, /membership\.tenantId\(\)/);
  assert.match(controller, /requireStaff\(membership\)/);\n  assert.match(controller, /monthly-summary/);\n  assert.match(controller, /completed_count/);\n  assert.match(controller, /absent_count/);
});

test("booking creation validates active clients and services, overlap and idempotent retries", () => {
  assert.match(controller, /idempotency_key = \?/);
  assert.match(controller, /FOR UPDATE/);
  assert.match(controller, /starts_at < \? AND ends_at > \?/);
  assert.match(controller, /status = 'ACTIVE'/);
  assert.match(controller, /status = 'CONFIRMED'/);
  assert.match(controller, /Idempotency key was already used for a different booking/);
});

test("booking lifecycle schema has tenant-scoped foreign keys and unique idempotency", () => {
  assert.match(schema, /FOREIGN KEY \(tenant_id, customer_id\) REFERENCES customers\(tenant_id, id\)/);
  assert.match(schema, /FOREIGN KEY \(tenant_id, service_id\) REFERENCES services\(tenant_id, id\)/);
  assert.match(schema, /UNIQUE \(tenant_id, idempotency_key\)/);
});
