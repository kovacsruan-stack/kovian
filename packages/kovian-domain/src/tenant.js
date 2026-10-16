import { DomainError, requiredString } from "./shared.js";

/** Defense-in-depth helper. The trusted server must derive actorTenantId from verified auth, never request input. */
export function assertTenantAccess(actorTenantId, resourceTenantId) {
  const actor = requiredString(actorTenantId, "actorTenantId", 200);
  const resource = requiredString(resourceTenantId, "resourceTenantId", 200);
  if (actor !== resource) throw new DomainError("Resource is outside the active tenant.", "TENANT_SCOPE_VIOLATION");
  return true;
}

/** Copies plain query filters without executing getters; trusted tenant scope always wins. */
export function tenantFilter(actorTenantId, filters = {}) {
  const tenantId = requiredString(actorTenantId, "actorTenantId", 200);
  if (!filters || typeof filters !== "object" || Array.isArray(filters) ||
      (Object.getPrototypeOf(filters) !== Object.prototype && Object.getPrototypeOf(filters) !== null)) {
    throw new DomainError("filters must be a plain object.", "INVALID_FILTER");
  }
  const keys = Reflect.ownKeys(filters);
  if (keys.some(key => typeof key === "symbol")) {
    throw new DomainError("filters must not contain symbol keys.", "INVALID_FILTER");
  }
  const result = {};
  for (const key of keys) {
    if (key === "tenantId") continue;
    const descriptor = Object.getOwnPropertyDescriptor(filters, key);
    if (!descriptor || !descriptor.enumerable || !Object.hasOwn(descriptor, "value")) {
      throw new DomainError("filters must contain only enumerable data properties.", "INVALID_FILTER", { field: key });
    }
    Object.defineProperty(result, key, {
      value: descriptor.value,
      enumerable: true,
      configurable: false,
      writable: false,
    });
  }
  Object.defineProperty(result, "tenantId", {
    value: tenantId,
    enumerable: true,
    configurable: false,
    writable: false,
  });
  return Object.freeze(result);
}

/** Role checks are an additional application policy; authentication must happen before calling this function. */
export function requireRole(actor, allowedRoles) {
  if (!actor || typeof actor !== "object") throw new DomainError("Authenticated actor required.", "UNAUTHENTICATED");
  const tenantId = requiredString(actor.tenantId, "tenantId", 200);
  const userId = requiredString(actor.userId, "userId", 200);
  if (!Array.isArray(allowedRoles) || !allowedRoles.includes(actor.role)) throw new DomainError("Insufficient role.", "FORBIDDEN");
  return Object.freeze({ tenantId, userId, role: actor.role });
}
