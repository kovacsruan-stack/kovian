import { describe, expect, it } from "vitest";
import { sanitizeKoviMetadata } from "./kovi-context-sanitizer.js";

describe("KOVI context sanitizer", () => {
  it("redacts credentials recursively", () => {
    expect(sanitizeKoviMetadata({
      provider: "openai",
      apiKey: "secret",
      jwt: "signed-token",
      serviceCredential: "credential-value",
      passphrase: "phrase",
      auth: "auth-value",
      sessionKey: "session-secret",
      nested: { authorization: "Bearer secret", safe: "ok" },
      entries: [{ api_key: "array-secret", label: "safe" }, { token: "array-token" }],
    })).toEqual({
      provider: "openai",
      apiKey: "[REDACTED]",
      jwt: "[REDACTED]",
      serviceCredential: "[REDACTED]",
      passphrase: "[REDACTED]",
      auth: "[REDACTED]",
      sessionKey: "[REDACTED]",
      nested: { authorization: "[REDACTED]", safe: "ok" },
      entries: [{ api_key: "[REDACTED]", label: "safe" }, { token: "[REDACTED]" }],
    });
  });

  it("handles circular metadata without throwing", () => {
    const metadata: Record<string, unknown> = { label: "safe" }
    metadata.self = metadata
    expect(sanitizeKoviMetadata(metadata)).toEqual({
      label: "safe",
      self: { circularReference: "[Circular]" },
    })
  });
});
