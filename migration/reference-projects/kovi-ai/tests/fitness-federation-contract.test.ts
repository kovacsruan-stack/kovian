import { describe, expect, it } from "vitest";
import { HmacDomainServiceSigner } from "../src/core/security/domain-service-signature.js";

describe("Fitness federation contract", () => {
  it("issues the exact claims required by the Fitness Student 360 surface", () => {
    const signer = new HmacDomainServiceSigner("12345678901234567890123456789012", 60);
    const identity = signer.sign({
      service: "kovian-fitness",
      domain: "fitness",
      workspaceId: "11111111-1111-4111-8111-111111111111",
      userId: "22222222-2222-4222-8222-222222222222",
      permissions: ["fitness.read"],
      allowedTools: ["fitness.get_student_context"],
      issuedAt: "",
      expiresAt: "",
      nonce: "nonce-12345678"
    });
    expect(identity.service).toBe("kovian-fitness");
    expect(identity.domain).toBe("fitness");
    expect(identity.permissions).toEqual(["fitness.read"]);
    expect(identity.allowedTools).toEqual(["fitness.get_student_context"]);
  });
});
