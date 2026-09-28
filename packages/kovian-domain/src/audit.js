import { DomainError, requiredString, optionalString, createId } from "./shared.js";

function assertJsonValue(value, path = "payload", ancestors = new WeakSet()) {
  if (value === null || typeof value === "string" || typeof value === "boolean") return;
  if (typeof value === "number" && Number.isFinite(value)) return;
  if (typeof value !== "object") {
    throw new DomainError(`${path} must contain only JSON-safe values.`, "INVALID_AUDIT_PAYLOAD", { path });
  }
  if (ancestors.has(value)) {
    throw new DomainError(`${path} must not contain circular references.`, "INVALID_AUDIT_PAYLOAD", { path });
  }
  if (!Array.isArray(value) && Object.getPrototypeOf(value) !== Object.prototype && Object.getPrototypeOf(value) !== null) {
    throw new DomainError(`${path} must contain only plain objects and arrays.`, "INVALID_AUDIT_PAYLOAD", { path });
  }
  ancestors.add(value);
  if (Array.isArray(value)) {
    value.forEach((item, index) => assertJsonValue(item, `${path}[${index}]`, ancestors));
  } else {
    for (const [key, item] of Object.entries(value)) {
      assertJsonValue(item, `${path}.${key}`, ancestors);
    }
  }
  ancestors.delete(value);
}

function deepFreeze(value, seen = new WeakSet()) {
  if (value === null || (typeof value !== "object" && typeof value !== "function")) return value;
  if (seen.has(value)) return value;
  seen.add(value);
  for (const key of Reflect.ownKeys(value)) deepFreeze(value[key], seen);
  return Object.freeze(value);
}

export function createAuditEvent(input, now = new Date()) {
  if (!input || typeof input !== "object" || Array.isArray(input)) {
    throw new DomainError("Audit event input must be an object.", "INVALID_AUDIT_EVENT");
  }
  if (!(now instanceof Date) || Number.isNaN(now.getTime())) {
    throw new DomainError("now must be a valid Date.", "INVALID_TIMESTAMP");
  }
  const occurredAt = input.occurredAt ?? now.toISOString();
  if (typeof occurredAt !== "string" || Number.isNaN(Date.parse(occurredAt))) {
    throw new DomainError("occurredAt must be a valid timestamp.", "INVALID_TIMESTAMP", { field: "occurredAt" });
  }
  const payload = input.payload ?? {};
  if (!payload || typeof payload !== "object" || Array.isArray(payload) ||
      (Object.getPrototypeOf(payload) !== Object.prototype && Object.getPrototypeOf(payload) !== null)) {
    throw new DomainError("payload must be a plain object.", "INVALID_AUDIT_PAYLOAD");
  }
  assertJsonValue(payload);
  const event = {
    id: input.id ? requiredString(input.id, "id", 128) : createId("evt"),
    type: requiredString(input.type, "type", 120),
    actorId: requiredString(input.actorId, "actorId", 200),
    tenantId: requiredString(input.tenantId, "tenantId", 200),
    resourceType: requiredString(input.resourceType, "resourceType", 120),
    resourceId: requiredString(input.resourceId, "resourceId", 200),
    occurredAt: new Date(occurredAt).toISOString(),
    correlationId: optionalString(input.correlationId, "correlationId", 200),
    payload: structuredClone(payload),
  };
  return deepFreeze(event);
}
