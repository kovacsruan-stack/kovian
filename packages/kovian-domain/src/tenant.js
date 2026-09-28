import { requiredString } from "./shared.js";
import { DomainError } from "./shared.js";

/** Defense-in-depth helper. The trusted server must derive actorTenantId from verified auth, never request input. */
export function assertTenantAccess(actorTenantId, resourceTenantId) {
  const actor = requiredString(actorTenantId, "actorTenantId", 200);
  const resource = requiredString(resourceTenantId, "resourceTenantId", 200);
  if (actor !== resource) throw new DomainError("Resource is outside the active tenant.", "TENANT_SCOPE_VIOLATION");
  return true;
}

/** Adds a trusted tenant filter to a query object without allowing callers to override it. */
export function tenantFilter(actorTenantId, filters = {}) {
  const tenantId = requiredString(actorTenantId, "actorTenantId", 200);
  if (!filters || typeof filters !== "object" || Array.isArray(filters)) throw new DomainError("filters must be an object.", "INVALID_FILTER");
  return Object.freeze({ ...filters, tenantId });
}

/** Role checks are an additional application policy; authentication must happen before calling this function. */
export function requireRole(actor, allowedRoles) {
  if (!actor || typeof actor !== "object") throw new DomainError("Authenticated actor required.", "UNAUTHENTICATED");
  const tenantId = requiredString(actor.tenantId, "tenantId", 200);
  const userId = requiredString(actor.userId, "userId", 200);
  if (!Array.isArray(allowedRoles) || !allowedRoles.includes(actor.role)) throw new DomainError("Insufficient role.", "FORBIDDEN");
  return Object.freeze({ tenantId, userId, role: actor.role });
}
