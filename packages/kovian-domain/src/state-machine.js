import { DomainError, enumValue, requiredString } from "./shared.js";

/** Applies an explicit state transition. Call from a trusted service after authorization. */
export function transitionState(current, next, transitions, field = "status") {
  const from = requiredString(current, field, 80);
  const to = requiredString(next, field, 80);
  const allowed = transitions[from];
  if (!allowed) throw new DomainError(`Unknown current ${field}: ${from}.`, "UNKNOWN_STATE", { field, from });
  if (!allowed.includes(to)) throw new DomainError(`Transition from ${from} to ${to} is not allowed.`, "INVALID_TRANSITION", { field, from, to, allowed });
  return to;
}

export const PAYMENT_TRANSITIONS = Object.freeze({
  pending: Object.freeze(["paid", "overdue", "void"]),
  overdue: Object.freeze(["paid", "void"]),
  paid: Object.freeze([]),
  void: Object.freeze([]),
});
export const ORDER_TRANSITIONS = Object.freeze({
  draft: Object.freeze(["submitted", "cancelled"]),
  submitted: Object.freeze(["paid", "cancelled"]),
  paid: Object.freeze(["processing", "refunded"]),
  processing: Object.freeze(["fulfilled", "refunded"]),
  fulfilled: Object.freeze([]),
  refunded: Object.freeze([]),
  cancelled: Object.freeze([]),
});
export function transitionPayment(payment, nextStatus, { paidDate = null } = {}) {
  const status = transitionState(payment.status, nextStatus, PAYMENT_TRANSITIONS);
  if (status === "paid") {
    if (!paidDate || Number.isNaN(Date.parse(paidDate))) throw new DomainError("A payment transition to paid requires a valid paidDate.", "PAID_DATE_REQUIRED");
  } else if (paidDate) {
    throw new DomainError("paidDate is only valid when transitioning to paid.", "UNEXPECTED_PAID_DATE");
  }
  return { ...payment, status, paidDate: status === "paid" ? new Date(paidDate).toISOString().slice(0, 10) : null };
}
