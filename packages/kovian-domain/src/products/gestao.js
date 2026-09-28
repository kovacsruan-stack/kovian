import { DomainError, requiredString, optionalString, enumValue, finiteNumber, createId, isoDate } from "../shared.js";
import { sumMinorUnits } from "../money.js";

export function createStudent(input) {
  const phone = optionalString(input.phone, "phone", 40);
  const monthlyFeeMinor = finiteNumber(input.monthlyFeeMinor, "monthlyFeeMinor", { min: 0, max: Number.MAX_SAFE_INTEGER, integer: true });
  const dueDay = finiteNumber(input.dueDay ?? 10, "dueDay", { min: 1, max: 31, integer: true });
  return {
    id: input.id ?? createId("student"),
    tenantId: requiredString(input.tenantId, "tenantId", 200),
    name: requiredString(input.name, "name", 160),
    phone,
    modalityId: requiredString(input.modalityId, "modalityId", 120),
    frequencyPerWeek: finiteNumber(input.frequencyPerWeek, "frequencyPerWeek", { min: 1, max: 14, integer: true }),
    monthlyFeeMinor,
    dueDay,
    startedOn: isoDate(input.startedOn, "startedOn"),
    status: enumValue(input.status ?? "active", ["active", "paused", "cancelled"]),
    notes: optionalString(input.notes, "notes", 2000),
  };
}

export function createModality(input) {
  return {
    id: input.id ?? createId("modality"),
    tenantId: requiredString(input.tenantId, "tenantId", 200),
    name: requiredString(input.name, "name", 120),
    description: optionalString(input.description, "description", 1000),
    priceMinor: finiteNumber(input.priceMinor, "priceMinor", { min: 0, max: Number.MAX_SAFE_INTEGER, integer: true }),
    frequencyPerWeek: finiteNumber(input.frequencyPerWeek, "frequencyPerWeek", { min: 1, max: 14, integer: true }),
    active: input.active !== false,
  };
}

export function createPayment(input) {
  const amountMinor = finiteNumber(input.amountMinor, "amountMinor", { min: 1, max: Number.MAX_SAFE_INTEGER, integer: true });
  const dueDate = isoDate(input.dueDate, "dueDate");
  const paidDate = input.paidDate ? isoDate(input.paidDate, "paidDate") : null;
  const status = enumValue(input.status ?? (paidDate ? "paid" : "pending"), ["pending", "paid", "overdue", "void"]);
  if (status === "paid" && !paidDate) {
    throw new DomainError("Paid payments require paidDate.", "PAID_DATE_REQUIRED");
  }
  if (status !== "paid" && paidDate) {
    throw new DomainError("Only paid payments may have paidDate.", "UNEXPECTED_PAID_DATE");
  }
  const referenceMonth = input.referenceMonth;
  if (typeof referenceMonth !== "string" || !/^\\d{4}-(0[1-9]|1[0-2])$/.test(referenceMonth)) {
    throw new DomainError("referenceMonth must use YYYY-MM.", "INVALID_REFERENCE_MONTH");
  }
  return {
    id: input.id ?? createId("payment"),
    tenantId: requiredString(input.tenantId, "tenantId", 200),
    studentId: requiredString(input.studentId, "studentId", 200),
    amountMinor,
    dueDate,
    paidDate,
    status,
    referenceMonth,
  };
}

export function summarizePayments(payments) {
  if (!Array.isArray(payments)) throw new DomainError("payments must be an array.", "INVALID_PAYMENTS");
  for (const payment of payments) {
    if (!payment || typeof payment !== "object" ||
        !["pending", "paid", "overdue", "void"].includes(payment.status)) {
      throw new DomainError("Payment summary contains an invalid payment.", "INVALID_PAYMENT");
    }
    if (!Number.isSafeInteger(payment.amountMinor) || payment.amountMinor < 0) {
      throw new DomainError("Payment amounts must be non-negative integer minor units.", "INVALID_MONEY");
    }
  }
  const relevant = payments.filter(payment => payment.status !== "void");
  return {
    count: relevant.length,
    paidMinor: sumMinorUnits(relevant.filter(payment => payment.status === "paid").map(payment => payment.amountMinor)),
    outstandingMinor: sumMinorUnits(relevant.filter(payment => payment.status === "pending" || payment.status === "overdue").map(payment => payment.amountMinor)),
    overdueCount: relevant.filter(payment => payment.status === "overdue").length,
  };
}
