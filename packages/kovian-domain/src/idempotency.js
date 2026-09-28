import { DomainError, requiredString } from "./shared.js";

/** Stable, caller-supplied key validation. Store and enforce uniqueness on the server. */
export function validateIdempotencyKey(value) {
  const key = requiredString(value, "idempotencyKey", 128);
  if (!/^[A-Za-z0-9._:-]{8,128}$/.test(key)) {
    throw new DomainError("idempotencyKey must be 8-128 safe characters.", "INVALID_IDEMPOTENCY_KEY");
  }
  return key;
}

function canonicalizeValue(value, path, ancestors) {
  if (value === null || typeof value === "string" || typeof value === "boolean") return JSON.stringify(value);
  if (typeof value === "number") {
    if (!Number.isFinite(value)) throw new DomainError("Canonical data must contain finite numbers.", "INVALID_CANONICAL_DATA", { path });
    return JSON.stringify(value);
  }
  if (typeof value !== "object") throw new DomainError("Canonical data must be JSON-safe.", "INVALID_CANONICAL_DATA", { path });
  if (ancestors.has(value)) throw new DomainError("Canonical data must not contain circular references.", "CIRCULAR_CANONICAL_DATA", { path });
  if (!Array.isArray(value) && Object.getPrototypeOf(value) !== Object.prototype && Object.getPrototypeOf(value) !== null) {
    throw new DomainError("Canonical data must use plain objects and arrays.", "INVALID_CANONICAL_DATA", { path });
  }
  if (Reflect.ownKeys(value).some(key => typeof key === "symbol")) throw new DomainError("Canonical data must not contain symbol keys.", "INVALID_CANONICAL_DATA", { path });
  ancestors.add(value);
  let result;
  if (Array.isArray(value)) {
    const ownKeys = Reflect.ownKeys(value);
    if (ownKeys.some(key => key !== "length" && (!/^(0|[1-9]\\d*)$/.test(key) || Number(key) >= value.length))) {
      throw new DomainError("Canonical arrays must not contain extra properties.", "INVALID_CANONICAL_DATA", { path });
    }
    const parts = [];
    for (let index = 0; index < value.length; index += 1) {
      if (!Object.hasOwn(value, index)) throw new DomainError("Canonical arrays must not contain holes.", "INVALID_CANONICAL_DATA", { path, index });
      const descriptor = Object.getOwnPropertyDescriptor(value, String(index));
      if (!descriptor || !Object.hasOwn(descriptor, "value") || !descriptor.enumerable) {
        throw new DomainError("Canonical arrays must contain enumerable data properties.", "INVALID_CANONICAL_DATA", { path, index });
      }
      parts.push(canonicalizeValue(descriptor.value, `${path}[${index}]`, ancestors));
    }
    result = `[${parts.join(",")}]`;
  } else {
    const ownKeys = Reflect.ownKeys(value);
    if (ownKeys.some(key => typeof key === "string" && !Object.prototype.propertyIsEnumerable.call(value, key))) {
      throw new DomainError("Canonical objects must not contain non-enumerable properties.", "INVALID_CANONICAL_DATA", { path });
    }
    const keys = Object.keys(value).sort();
    result = `{${keys.map(key => {
      const descriptor = Object.getOwnPropertyDescriptor(value, key);
      if (!descriptor || !Object.hasOwn(descriptor, "value")) {
        throw new DomainError("Canonical objects must not contain accessors.", "INVALID_CANONICAL_DATA", { path: `${path}.${key}` });
      }
      return `${JSON.stringify(key)}:${canonicalizeValue(descriptor.value, `${path}.${key}`, ancestors)}`;
    }).join(",")}}`;
  }
  ancestors.delete(value);
  return result;
}

/** Canonicalizes JSON-safe data for comparison; this is not a cryptographic hash. */
export function canonicalize(value) {
  return canonicalizeValue(value, "$", new WeakSet());
}
