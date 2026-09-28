import { requiredString, optionalString, isoDate, createId } from "./shared.js";

export function createAuditEvent(input, now = new Date()) {
  const occurredAt = input.occurredAt ?? now.toISOString();
  if (typeof occurredAt !== "string" || Number.isNaN(Date.parse(occurredAt))) throw new Error("occurredAt must be a valid timestamp.");
  const payload = input.payload ?? {};
  if (!payload || typeof payload !== "object" || Array.isArray(payload)) throw new Error("payload must be an object.");
  return Object.freeze({
    id: input.id ? requiredString(input.id, "id", 128) : createId("evt"),
    type: requiredString(input.type, "type", 120),
    actorId: requiredString(input.actorId, "actorId", 200),
    tenantId: requiredString(input.tenantId, "tenantId", 200),
    resourceType: requiredString(input.resourceType, "resourceType", 120),
    resourceId: requiredString(input.resourceId, "resourceId", 200),
    occurredAt: new Date(occurredAt).toISOString(),
    correlationId: optionalString(input.correlationId, "correlationId", 200),
    payload: structuredClone(payload),
  });
}
