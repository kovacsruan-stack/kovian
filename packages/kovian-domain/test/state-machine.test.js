import test from "node:test";
import assert from "node:assert/strict";
import { transitionState, transitionPayment, PAYMENT_TRANSITIONS, ORDER_TRANSITIONS, validateIdempotencyKey, canonicalize } from "../src/index.js";

test("payment state transitions reject terminal-state changes", () => {
  assert.equal(transitionState("pending","paid",PAYMENT_TRANSITIONS),"paid");
  assert.throws(() => transitionState("paid","pending",PAYMENT_TRANSITIONS), { code:"INVALID_TRANSITION" });
});
test("payment transition requires a valid paid date", () => {
  assert.throws(() => transitionPayment({status:"pending",paidDate:null},"paid"), { code:"PAID_DATE_REQUIRED" });
  assert.equal(transitionPayment({status:"pending",paidDate:null},"paid",{paidDate:"2026-09-27"}).paidDate,"2026-09-27");
});
test("order state machine blocks skipping payment and fulfillment stages", () => {
  assert.throws(() => transitionState("submitted","fulfilled",ORDER_TRANSITIONS), { code:"INVALID_TRANSITION" });
  assert.equal(transitionState("processing","fulfilled",ORDER_TRANSITIONS),"fulfilled");
});
test("idempotency keys are bounded and object canonicalization ignores key order", () => {
  assert.equal(validateIdempotencyKey("req-123456"),"req-123456");
  assert.throws(() => validateIdempotencyKey("x"));
  assert.equal(canonicalize({b:2,a:1}),canonicalize({a:1,b:2}));
});

test("canonicalization rejects values that JSON would silently alter", () => {
  assert.throws(() => canonicalize({ value: undefined }), { code:"INVALID_CANONICAL_DATA" });
  assert.throws(() => canonicalize({ value: Number.NaN }), { code:"INVALID_CANONICAL_DATA" });
  assert.throws(() => canonicalize([, 1]), { code:"INVALID_CANONICAL_DATA" });
  const cyclic = {};
  cyclic.self = cyclic;
  assert.throws(() => canonicalize(cyclic), { code:"CIRCULAR_CANONICAL_DATA" });
});

test("canonicalization preserves array order and normalizes nested object key order", () => {
  assert.equal(canonicalize({ z:[{b:2,a:1}, true], a:null }), '{"a":null,"z":[{"a":1,"b":2},true]}');
});

test("state transitions reject inherited states and malformed transition maps", () => {
  assert.throws(() => transitionState("toString", "x", {}), { code:"UNKNOWN_STATE" });
  assert.throws(() => transitionState("pending", "paid", null), { code:"INVALID_TRANSITIONS" });
  assert.throws(() => transitionState("pending", "paid", { pending: "paid" }), { code:"INVALID_TRANSITIONS" });
});

test("payment paidDate must be a real ISO calendar date", () => {
  assert.throws(() => transitionPayment({status:"pending"}, "paid", {paidDate:"2026-02-30"}), { code:"PAID_DATE_REQUIRED" });
  assert.throws(() => transitionPayment({status:"pending"}, "paid", {paidDate:"2026-09-27T12:00:00Z"}), { code:"PAID_DATE_REQUIRED" });
  assert.equal(transitionPayment({status:"pending"}, "paid", {paidDate:"2026-09-27"}).paidDate, "2026-09-27");
  assert.throws(() => transitionPayment(null, "paid", {paidDate:"2026-09-27"}), { code:"INVALID_PAYMENT" });
});

test("canonicalization rejects accessors, hidden fields, and array extras", () => {
  const getter = {};
  Object.defineProperty(getter, "value", { enumerable:true, get() { throw new Error("must not execute"); } });
  assert.throws(() => canonicalize(getter), { code:"INVALID_CANONICAL_DATA" });
  const hidden = {};
  Object.defineProperty(hidden, "secret", { enumerable:false, value:"x" });
  assert.throws(() => canonicalize(hidden), { code:"INVALID_CANONICAL_DATA" });
  const extra = [1];
  extra.label = "x";
  assert.throws(() => canonicalize(extra), { code:"INVALID_CANONICAL_DATA" });
});
