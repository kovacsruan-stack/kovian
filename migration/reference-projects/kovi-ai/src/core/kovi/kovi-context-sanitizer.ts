const SECRET_KEYS = /(?:api[_-]?key|token|secret|password|passphrase|authorization|\\bauth\\b|cookie|private[_-]?key|credential|session[_-]?key|\\bjwt\\b)/i;

export function sanitizeKoviMetadata(
  metadata: Record<string, unknown>,
): Record<string, unknown> {
  return sanitizeObject(metadata, new WeakSet<object>())
}

function sanitizeObject(
  value: Record<string, unknown>,
  ancestors: WeakSet<object>,
): Record<string, unknown> {
  if (ancestors.has(value)) return { circularReference: "[Circular]" }
  ancestors.add(value)
  const result = Object.fromEntries(
    Object.entries(value).map(([key, nested]) => [
      key,
      SECRET_KEYS.test(key) ? "[REDACTED]" : sanitizeValue(nested, ancestors),
    ]),
  )
  ancestors.delete(value)
  return result
}

function sanitizeValue(value: unknown, ancestors: WeakSet<object>): unknown {
  if (Array.isArray(value)) {
    if (ancestors.has(value)) return "[Circular]"
    ancestors.add(value)
    const result = value.map(item => sanitizeValue(item, ancestors))
    ancestors.delete(value)
    return result
  }
  if (!value || typeof value !== "object") return value
  return sanitizeObject(value as Record<string, unknown>, ancestors)
}
