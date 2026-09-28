import { requiredString } from "./shared.js";

/** Stable, caller-supplied key validation. Store and enforce uniqueness on the server. */
export function validateIdempotencyKey(value) {
  const key = requiredString(value, "idempotencyKey", 128);
  if (!/^[A-Za-z0-9._:-]{8,128}$/.test(key)) throw new Error("idempotencyKey must be 8-128 safe characters.");
  return key;
}

/** Canonicalizes JSON-like request data for comparison; this is not a cryptographic hash. */
export function canonicalize(value) {
  if (value === null || typeof value !== "object") return JSON.stringify(value);
  if (Array.isArray(value)) return `[${value.map(canonicalize).join(",")}]`;
  return `{${Object.keys(value).sort().map(key => `${JSON.stringify(key)}:${canonicalize(value[key])}`).join(",")}}`;
}
