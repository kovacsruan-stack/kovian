export class DomainError extends Error {
  constructor(message, code = "INVALID_INPUT", details = undefined) {
    super(message);
    this.name = "DomainError";
    this.code = code;
    this.details = details;
  }
}

export function requiredString(value, field, max = 200) {
  if (typeof value !== "string" || !value.trim()) {
    throw new DomainError(`${field} is required.`, "REQUIRED_FIELD", { field });
  }
  const normalized = value.trim();
  if (normalized.length > max) {
    throw new DomainError(`${field} must be at most ${max} characters.`, "FIELD_TOO_LONG", { field, max });
  }
  return normalized;
}

export function optionalString(value, field, max = 1000) {
  if (value == null || value === "") return "";
  if (typeof value !== "string") throw new DomainError(`${field} must be text.`, "INVALID_FIELD", { field });
  if (value.trim().length > max) throw new DomainError(`${field} is too long.`, "FIELD_TOO_LONG", { field, max });
  return value.trim();
}

export function finiteNumber(value, field, { min = 0, max = Number.MAX_SAFE_INTEGER, integer = false } = {}) {
  const number = typeof value === "number" ? value : Number(value);
  if (!Number.isFinite(number) || number < min || number > max || (integer && !Number.isInteger(number))) {
    throw new DomainError(`${field} is outside the allowed range.`, "INVALID_NUMBER", { field, min, max, integer });
  }
  return number;
}

export function isoDate(value, field = "date") {
  if (typeof value !== "string" || !/^\d{4}-\d{2}-\d{2}$/.test(value)) {
    throw new DomainError(`${field} must use YYYY-MM-DD.`, "INVALID_DATE", { field });
  }
  const date = new Date(`${value}T00:00:00.000Z`);
  if (Number.isNaN(date.getTime()) || date.toISOString().slice(0, 10) !== value) {
    throw new DomainError(`${field} is not a valid calendar date.`, "INVALID_DATE", { field });
  }
  return value;
}

export function enumValue(value, allowed, field = "status") {
  if (!allowed.includes(value)) throw new DomainError(`${field} must be one of: ${allowed.join(", ")}.`, "INVALID_ENUM", { field, allowed });
  return value;
}

export function createId(prefix = "rec") {
  return `${prefix}_${globalThis.crypto?.randomUUID?.() ?? `${Date.now().toString(36)}_${Math.random().toString(36).slice(2)}`}`;
}

export function page(items, { limit = 25, cursor = 0 } = {}) {
  const size = finiteNumber(limit, "limit", { min: 1, max: 100, integer: true });
  const offset = finiteNumber(cursor, "cursor", { min: 0, max: Number.MAX_SAFE_INTEGER, integer: true });
  return { items: items.slice(offset, offset + size), nextCursor: offset + size < items.length ? offset + size : null, total: items.length };
}
