import { describe, expect, it } from "vitest";
import { HmacDomainServiceSigner } from "../src/core/security/domain-service-signature.js";

describe("domain service identity", () => {
  it("verifies an issued identity", () => {
    const signer = new HmacDomainServiceSigner("12345678901234567890123456789012", 60);
    const identity = signer.sign({
      service: "fitness",
      domain: "fitness",
      workspaceId: "11111111-1111-4111-8111-111111111111",
      userId: "22222222-2222-4222-8222-222222222222",
      permissions: ["fitness.read"],
      allowedTools: ["fitness.get_student"],
      issuedAt: new Date().toISOString(),
      expiresAt: new Date(Date.now() + 60000).toISOString(),
      nonce: "nonce-12345678"
    });
    expect(signer.verify(identity)).toBe(true);
    expect(signer.verify({ ...identity, allowedTools: ["finance.get_balance"] })).toBe(false);
  });
});
