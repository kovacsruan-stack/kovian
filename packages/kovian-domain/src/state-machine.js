import { DomainError, isoDate, requiredString } from "./shared.js";

/** Applies an explicit state transition. Call from a trusted service after authorization. */
export function transitionState(current, next, transitions, field = "status") {
  const from = requiredString(current, field, 80);
  const to = requiredString(next, field, 80);
  if (!transitions || typeof transitions !== "object" || Array.isArray(transitions)) {
    throw new DomainError("transitions must be an object.", "INVALID_TRANSITIONS", { field });
  }
  if (!Object.hasOwn(transitions, from)) {
    throw new DomainError(`Unknown current ${field}: ${from}.`, "UNKNOWN_STATE", { field, from });
  }
  const allowed = transitions[from];
  if (!Array.isArray(allowed)) {
    throw new DomainError(`Transitions for ${from} must be an array.`, "INVALID_TRANSITIONS", { field, from });
  }
  if (!allowed.includes(to)) {
    throw new DomainError(`Transition from ${from} to ${to} is not allowed.`, "INVALID_TRANSITION", { field, from, to, allowed });
  }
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
  if (!payment || typeof payment !== "object" || Array.isArray(payment)) {
    throw new DomainError("payment must be an object.", "INVALID_PAYMENT");
  }
  const status = transitionState(payment.status, nextStatus, PAYMENT_TRANSITIONS);
  if (status === "paid") {
    try {
      isoDate(paidDate, "paidDate");
    } catch {
      throw new DomainError("A payment transition to paid requires a valid YYYY-MM-DD paidDate.", "PAID_DATE_REQUIRED");
    }
  } else if (paidDate != null) {
    throw new DomainError("paidDate is only valid when transitioning to paid.", "UNEXPECTED_PAID_DATE");
  }
  return { ...payment, status, paidDate: status === "paid" ? paidDate : null };
}
