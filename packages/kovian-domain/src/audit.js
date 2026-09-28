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
  if (Reflect.ownKeys(value).some(key => typeof key === "symbol")) {
    throw new DomainError(`${path} must not contain symbol keys.`, "INVALID_AUDIT_PAYLOAD", { path });
  }

  ancestors.add(value);
  if (Array.isArray(value)) {
    const ownKeys = Reflect.ownKeys(value);
    if (ownKeys.some(key => key !== "length" && (!/^(0|[1-9]\\d*)$/.test(key) || Number(key) >= value.length))) {
      throw new DomainError(`${path} arrays must not contain extra properties.`, "INVALID_AUDIT_PAYLOAD", { path });
    }
    for (let index = 0; index < value.length; index += 1) {
      if (!Object.hasOwn(value, index)) {
        throw new DomainError(`${path} arrays must not contain holes.`, "INVALID_AUDIT_PAYLOAD", { path, index });
      }
      const descriptor = Object.getOwnPropertyDescriptor(value, String(index));
      if (!descriptor || !Object.hasOwn(descriptor, "value") || !descriptor.enumerable) {
        throw new DomainError(`${path} must contain enumerable data properties.`, "INVALID_AUDIT_PAYLOAD", { path, index });
      }
      assertJsonValue(descriptor.value, `${path}[${index}]`, ancestors);
    }
  } else {
    for (const key of Object.keys(value)) {
      const descriptor = Object.getOwnPropertyDescriptor(value, key);
      if (!descriptor || !Object.hasOwn(descriptor, "value")) {
        throw new DomainError(`${path} must not contain accessor properties.`, "INVALID_AUDIT_PAYLOAD", { path: `${path}.${key}` });
      }
      assertJsonValue(descriptor.value, `${path}.${key}`, ancestors);
    }
    if (Reflect.ownKeys(value).some(key => typeof key === "string" && !Object.prototype.propertyIsEnumerable.call(value, key))) {
      throw new DomainError(`${path} must not contain non-enumerable properties.`, "INVALID_AUDIT_PAYLOAD", { path });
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
  let clonedPayload;
  try {
    clonedPayload = structuredClone(payload);
  } catch {
    throw new DomainError("payload could not be safely cloned.", "INVALID_AUDIT_PAYLOAD");
  }
  const event = {
    id: input.id ? requiredString(input.id, "id", 128) : createId("evt"),
    type: requiredString(input.type, "type", 120),
    actorId: requiredString(input.actorId, "actorId", 200),
    tenantId: requiredString(input.tenantId, "tenantId", 200),
    resourceType: requiredString(input.resourceType, "resourceType", 120),
    resourceId: requiredString(input.resourceId, "resourceId", 200),
    occurredAt: new Date(occurredAt).toISOString(),
    correlationId: optionalString(input.correlationId, "correlationId", 200),
    payload: clonedPayload,
  };
  return deepFreeze(event);
}
