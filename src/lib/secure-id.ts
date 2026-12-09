/**
 * Generate opaque idempotency keys without ever falling back to non-cryptographic randomness.
 *
 * randomUUID is preferred. getRandomValues keeps supported secure contexts and
 * older browsers working; if cryptographic randomness is unavailable, fail closed.
 */
export function createSecureIdempotencyKey(): string {
  const cryptoProvider = typeof crypto === "undefined" ? undefined : crypto;
  if (cryptoProvider && typeof cryptoProvider.randomUUID === "function") {
    return cryptoProvider.randomUUID();
  }
  if (!cryptoProvider || typeof cryptoProvider.getRandomValues !== "function") {
    throw new Error("Este navegador nÃ£o oferece geraÃ§Ã£o segura de chaves. Abra o Kovian em uma conexÃ£o segura.");
  }

  const bytes = cryptoProvider.getRandomValues(new Uint8Array(16));
  // RFC 4122 version 4 and variant bits, for consistent UUID formatting.
  bytes[6] = (bytes[6] & 0x0f) | 0x40;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;
  const hex = Array.from(bytes, value => value.toString(16).padStart(2, "0")).join("");
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}
