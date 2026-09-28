import test from "node:test";
import assert from "node:assert/strict";
import { DomainError, createId, finiteNumber, toMinorUnits, summarizeLedger, createLedgerEntry, createContact, createAppointment, findAppointmentConflicts, reserveStock, completionRate, createAuditEvent, canExecuteTask, createTask, percentageChange, createWorkspace, enableProduct } from "../src/index.js";

test("required fields and contact email normalization", () => {
  assert.throws(() => createContact({ name: " " }), DomainError);
  assert.equal(createContact({ name: " Ana ", email: "ANA@EXAMPLE.COM" }).email, "ana@example.com");
});
test("integer minor units and ledger totals", () => {
  assert.equal(toMinorUnits(12.34), 1234);
  const rows = [
    createLedgerEntry({ description:"Venda", amountMinor:10000, direction:"income", date:"2026-09-01", category:"sales", accountId:"a" }),
    createLedgerEntry({ description:"Taxa", amountMinor:250, direction:"expense", date:"2026-09-02", category:"fees", accountId:"a" })
  ];
  assert.deepEqual(summarizeLedger(rows), { incomeMinor:10000, expenseMinor:250, balanceMinor:9750, entries:2 });
});
test("appointment overlap is detected for same owner and date", () => {
  const a = createAppointment({ title:"A", date:"2026-09-27", startTime:"10:00", endTime:"11:00", ownerId:"u1" });
  const b = createAppointment({ title:"B", date:"2026-09-27", startTime:"10:30", endTime:"11:30", ownerId:"u1" });
  assert.equal(findAppointmentConflicts(b,[a]).length,1);
  assert.equal(findAppointmentConflicts({...b,ownerId:"u2"},[a]).length,0);
});
test("stock reservation prevents negative inventory", () => {
  const product = { id:"p1", status:"active", stock:2 };
  assert.equal(reserveStock(product,2).stock,0);
  assert.throws(() => reserveStock(product,3), /Insufficient stock/);
});
test("course completion and zero-baseline percentage", () => {
  assert.equal(completionRate(3,4),75);
  assert.equal(percentageChange(0,0),0);
  assert.equal(percentageChange(5,0),null);
});
test("task execution requires approval when configured", () => {
  const task = createTask({ title:"Review PR", repository:"owner/repo", objective:"Review changes" });
  assert.equal(canExecuteTask(task),false);
  assert.equal(canExecuteTask({...task,approvedBy:"admin"}),true);
});
test("audit events require tenant, actor and resource identity", () => {
  const event = createAuditEvent({ type:"contact.created", actorId:"u1", tenantId:"t1", resourceType:"contact", resourceId:"c1", payload:{safe:true} });
  assert.equal(event.tenantId,"t1");
  assert.throws(() => createAuditEvent({ type:"x", actorId:"u1", resourceType:"contact", resourceId:"c1" }));
});
test("workspace product membership is unique", () => {
  const workspace = createWorkspace({ name:"Workspace", ownerId:"u1", productIds:["crm","crm"] });
  assert.deepEqual(enableProduct(workspace,"agenda").productIds,["crm","agenda"]);
});

test("audit events deeply freeze cloned payloads without freezing caller data", () => {
  const source = { nested: { tags: ["safe"] } };
  const event = createAuditEvent({ type:"record.created", actorId:"u1", tenantId:"t1", resourceType:"record", resourceId:"r1", payload:source });
  assert.notEqual(event.payload, source);
  assert.equal(Object.isFrozen(event), true);
  assert.equal(Object.isFrozen(event.payload), true);
  assert.equal(Object.isFrozen(event.payload.nested), true);
  assert.equal(Object.isFrozen(event.payload.nested.tags), true);
  assert.equal(Object.isFrozen(source), false);
  assert.throws(() => { event.payload.nested.tags.push("changed"); }, TypeError);
});

test("audit events reject invalid clock values and malformed event inputs", () => {
  assert.throws(() => createAuditEvent(null), { code:"INVALID_AUDIT_EVENT" });
  assert.throws(() => createAuditEvent({ type:"x", actorId:"u1", tenantId:"t1", resourceType:"r", resourceId:"1", occurredAt:"not-a-date" }), { code:"INVALID_TIMESTAMP" });
  assert.throws(() => createAuditEvent({ type:"x", actorId:"u1", tenantId:"t1", resourceType:"r", resourceId:"1" }, new Date("invalid")), { code:"INVALID_TIMESTAMP" });
});

test("audit payloads reject non-JSON values and circular references", () => {
  const base = { type:"record.created", actorId:"u1", tenantId:"t1", resourceType:"record", resourceId:"r1" };
  assert.throws(() => createAuditEvent({ ...base, payload:{ value: Number.NaN } }), { code:"INVALID_AUDIT_PAYLOAD" });
  assert.throws(() => createAuditEvent({ ...base, payload:{ value: new Date() } }), { code:"INVALID_AUDIT_PAYLOAD" });
  const cyclic = {};
  cyclic.self = cyclic;
  assert.throws(() => createAuditEvent({ ...base, payload:cyclic }), { code:"INVALID_AUDIT_PAYLOAD" });
});

test("numeric validation rejects null, booleans, and blank strings", () => {
  for (const value of [null, undefined, true, false, "", "   "]) {
    assert.throws(() => finiteNumber(value, "amount"), { code:"INVALID_NUMBER" });
    assert.throws(() => toMinorUnits(value), { code:"INVALID_NUMBER" });
  }
  assert.equal(finiteNumber("12.5", "amount"), 12.5);
});

test("generated IDs require a safe namespace prefix", () => {
  assert.match(createId("student"), /^student_/);
  assert.throws(() => createId("../admin"), { code:"INVALID_ID_PREFIX" });
  assert.throws(() => createId(""), { code:"REQUIRED_FIELD" });
});

test("audit payloads reject sparse arrays, accessors, and symbol keys", () => {
  const base = { type:"record.created", actorId:"u1", tenantId:"t1", resourceType:"record", resourceId:"r1" };
  assert.throws(() => createAuditEvent({ ...base, payload:{ values:[, "x"] } }), { code:"INVALID_AUDIT_PAYLOAD" });
  const getterPayload = {};
  Object.defineProperty(getterPayload, "secret", { enumerable:true, get() { throw new Error("must not execute"); } });
  assert.throws(() => createAuditEvent({ ...base, payload:getterPayload }), { code:"INVALID_AUDIT_PAYLOAD" });
  const symbolPayload = { safe:true };
  symbolPayload[Symbol("hidden")] = "value";
  assert.throws(() => createAuditEvent({ ...base, payload:symbolPayload }), { code:"INVALID_AUDIT_PAYLOAD" });
});
