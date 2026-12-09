import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const read = (path) => readFileSync(new URL(path, import.meta.url), "utf8");
const migration = read("../apps/api/src/main/resources/db/migration/V32__membership_monthly_class_target_and_portal_attendance.sql");
const membership = read("../apps/api/src/main/java/com/kovian/api/membership/MembershipController.java");
const portal = read("../apps/api/src/main/java/com/kovian/api/customer/CustomerPortalController.java");
const api = read("../src/lib/api.ts");
const dashboard = read("../src/CustomerDashboardPage.tsx");
const admin = read("../src/AuthGate.tsx");

test("monthly class target is nullable for legacy contracts and bounded for new contracts", () => {
  assert.match(migration, /ADD COLUMN monthly_class_target INTEGER/);
  assert.match(migration, /monthly_class_target IS NULL OR monthly_class_target BETWEEN 1 AND 500/);
  assert.match(membership, /@jakarta\.validation\.constraints\.Min\(1\).*@jakarta\.validation\.constraints\.Max\(500\).*Integer monthlyClassTarget/);
  assert.match(membership, /request\.monthlyClassTarget\(\)/);
});

test("portal attendance combines completed individual bookings and group attendance within tenant/customer scope", () => {
  assert.ok(portal.includes('@GetMapping("/api/portal/{tenantSlug}/attendance")'));
  assert.match(portal, /me\(tenantSlug, customerToken\)/);
  assert.match(portal, /b\.tenant_id = \? AND b\.customer_id = \?/);
  assert.match(portal, /e\.tenant_id = \? AND e\.customer_id = \?/);
  assert.match(portal, /JOIN scheduled_sessions ss ON ss\.tenant_id = e\.tenant_id AND ss\.id = e\.session_id/);
  assert.match(portal, /ATTENDED/);
  assert.match(portal, /YearMonth\.parse\(requestedMonth\)/);
  assert.match(portal, /atStartOfDay\(timezone\)/);
  assert.match(portal, /monthlyClassTarget,.*attendedCount/is);
  assert.match(migration, /idx_bookings_portal_attendance/);
  assert.match(migration, /idx_session_enrollments_portal_attendance/);
});

test("student dashboard shows plan goal, progress, monthly filtering and attendance records", () => {
  assert.match(api, /listCustomerPortalAttendanceBySession/);
  assert.match(api, /Attendance month must use the YYYY-MM format/);
  assert.match(dashboard, /Meu progresso no mês/);
  assert.match(dashboard, /type="month"/);
  assert.match(dashboard, /role="progressbar"/);
  assert.match(dashboard, /String\(attendanceProgress\) \+ "%"/);
  assert.match(dashboard, /concluído/);
  assert.match(dashboard, /Aulas do mês/);
  assert.match(dashboard, /record\.status === "ATTENDED"/);
  assert.match(admin, /Meta de aulas por mês \(opcional\)/);
});
