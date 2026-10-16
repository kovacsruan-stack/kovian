import { DomainError, finiteNumber } from "./shared.js";

export function toMinorUnits(value, field = "amount") {
  const amount = finiteNumber(value, field, { min: 0, max: 9_000_000_000 });
  const minor = Math.round((amount + Number.EPSILON) * 100);
  if (!Number.isSafeInteger(minor)) throw new DomainError(`${field} is too large.`, "INVALID_MONEY", { field });
  return minor;
}

export function formatMinorUnits(value, currency = "BRL", locale = "pt-BR") {
  if (!Number.isSafeInteger(value)) throw new DomainError("Minor units must be a safe integer.", "INVALID_MONEY");
  return new Intl.NumberFormat(locale, { style: "currency", currency }).format(value / 100);
}

export function sumMinorUnits(values) {
  return values.reduce((sum, value) => {
    if (!Number.isSafeInteger(value)) throw new DomainError("All amounts must be integer minor units.", "INVALID_MONEY");
    const next = sum + value;
    if (!Number.isSafeInteger(next)) throw new DomainError("Total exceeds safe integer range.", "INVALID_MONEY");
    return next;
  }, 0);
}
