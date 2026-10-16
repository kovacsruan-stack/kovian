import test from "node:test";
import assert from "node:assert/strict";
import { assertTenantAccess, tenantFilter, requireRole, createStudent, createPayment, summarizePayments } from "../src/index.js";

test("tenant access rejects cross-tenant resource access", () => {
  assert.equal(assertTenantAccess("tenant-a", "tenant-a"), true);
  assert.throws(() => assertTenantAccess("tenant-a", "tenant-b"), { code: "TENANT_SCOPE_VIOLATION" });
});
test("tenant filter cannot be overridden by caller input", () => {
  assert.deepEqual(tenantFilter("trusted-tenant", { status: "active", tenantId: "attacker" }), { status: "active", tenantId: "trusted-tenant" });
});
test("role check requires an authenticated actor and allowed role", () => {
  assert.deepEqual(requireRole({ userId:"u1", tenantId:"t1", role:"admin" }, ["admin"]), { userId:"u1", tenantId:"t1", role:"admin" });
  assert.throws(() => requireRole({ userId:"u1", tenantId:"t1", role:"viewer" }, ["admin"]), { code:"FORBIDDEN" });
});
test("student and payment records validate tenant and money fields", () => {
  const student = createStudent({ tenantId:"t1", name:"Ana", modalityId:"m1", frequencyPerWeek:2, monthlyFeeMinor:20000, startedOn:"2026-09-01" });
  assert.equal(student.monthlyFeeMinor, 20000);
  assert.throws(() => createStudent({ tenantId:"t1", name:"Ana", modalityId:"m1", frequencyPerWeek:2, monthlyFeeMinor:20.5, startedOn:"2026-09-01" }));
  assert.throws(() => createPayment({ tenantId:"t1", studentId:"s1", amountMinor:1000, dueDate:"2026-09-10", status:"paid", referenceMonth:"2026-09" }), /require paidDate/);
});
test("payment summary excludes void entries", () => {
  assert.deepEqual(summarizePayments([
    { status:"paid", amountMinor:1000 }, { status:"overdue", amountMinor:500 }, { status:"void", amountMinor:9999 }
  ]), { count:2, paidMinor:1000, outstandingMinor:500, overdueCount:1 });
});

test("payment summaries reject invalid records and overflowing totals", () => {
  assert.throws(() => summarizePayments({}), { code:"INVALID_PAYMENTS" });
  assert.throws(() => summarizePayments([{status:"paid",amountMinor:-1}]), { code:"INVALID_MONEY" });
  assert.throws(() => summarizePayments([{status:"paid",amountMinor:Number.MAX_SAFE_INTEGER},{status:"paid",amountMinor:1}]), { code:"INVALID_MONEY" });
});

test("payment creation returns typed validation errors for dates and billing month", () => {
  const base = { tenantId:"t1", studentId:"s1", amountMinor:1000, dueDate:"2026-09-10", referenceMonth:"2026-09" };
  assert.throws(() => createPayment({ ...base, status:"paid" }), { code:"PAID_DATE_REQUIRED" });
  assert.throws(() => createPayment({ ...base, referenceMonth:"2026-13" }), { code:"INVALID_REFERENCE_MONTH" });
  assert.throws(() => createPayment({ ...base, status:"pending", paidDate:"2026-09-10" }), { code:"UNEXPECTED_PAID_DATE" });
});
test("tenant filters reject getters, symbols and unusual prototypes without invoking accessors", () => {
  const getter = {};
  Object.defineProperty(getter, "secret", { enumerable: true, get() { throw new Error("must not execute"); } });
  assert.throws(() => tenantFilter("trusted", getter), { code: "INVALID_FILTER" });
  const symbol = { status: "active" };
  symbol[Symbol("hidden")] = "x";
  assert.throws(() => tenantFilter("trusted", symbol), { code: "INVALID_FILTER" });
  assert.throws(() => tenantFilter("trusted", Object.create({ inherited: true })), { code: "INVALID_FILTER" });
  const filters = tenantFilter("trusted", { status: "active" });
  assert.equal(Object.isFrozen(filters), true);
  assert.equal(Object.getOwnPropertyDescriptor(filters, "status").writable, false);
});
