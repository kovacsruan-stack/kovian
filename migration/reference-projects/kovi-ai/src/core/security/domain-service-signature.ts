import { createHmac, timingSafeEqual } from "node:crypto";
import type { KoviDomainServiceIdentity } from "../contracts/kovi-domain-service.js";

export interface DomainServiceSigner {
  sign(input: Omit<KoviDomainServiceIdentity, "signature">): KoviDomainServiceIdentity;
  verify(identity: KoviDomainServiceIdentity): boolean;
}

export class HmacDomainServiceSigner implements DomainServiceSigner {
  constructor(
    private readonly secret: string,
    private readonly ttlSeconds = 60,
    private readonly clockSkewSeconds = 5
  ) {
    if (secret.length < 32) {
      throw new Error("Domain service signing secret must contain at least 32 characters.");
    }
  }

  sign(input: Omit<KoviDomainServiceIdentity, "signature">): KoviDomainServiceIdentity {
    const now = Date.now();
    const issuedAt = new Date(now).toISOString();
    const expiresAt = new Date(now + this.ttlSeconds * 1000).toISOString();
    const payload = { ...input, issuedAt, expiresAt };
    return { ...payload, signature: this.signature(payload) };
  }

  verify(identity: KoviDomainServiceIdentity): boolean {
    const now = Date.now();
    const issued = new Date(identity.issuedAt).getTime();
    const expires = new Date(identity.expiresAt).getTime();

    if (!Number.isFinite(issued) || !Number.isFinite(expires)) return false;
    if (expires <= now) return false;
    if (issued > now + this.clockSkewSeconds * 1000) return false;
    if (issued < now - (this.ttlSeconds + this.clockSkewSeconds) * 1000) return false;
    if (expires - issued > (this.ttlSeconds + this.clockSkewSeconds) * 1000) return false;

    const expected = this.signature({
      service: identity.service,
      domain: identity.domain,
      workspaceId: identity.workspaceId,
      userId: identity.userId,
      permissions: identity.permissions,
      allowedTools: identity.allowedTools,
      issuedAt: identity.issuedAt,
      expiresAt: identity.expiresAt,
      nonce: identity.nonce
    });

    const a = Buffer.from(identity.signature, "hex");
    const b = Buffer.from(expected, "hex");
    return a.length === b.length && timingSafeEqual(a, b);
  }

  private signature(input: Omit<KoviDomainServiceIdentity, "signature">): string {
    const canonical = JSON.stringify({
      service: input.service,
      domain: input.domain,
      workspaceId: input.workspaceId,
      userId: input.userId,
      permissions: [...input.permissions].sort(),
      allowedTools: [...input.allowedTools].sort(),
      issuedAt: input.issuedAt,
      expiresAt: input.expiresAt,
      nonce: input.nonce
    });
    return createHmac("sha256", this.secret).update(canonical).digest("hex");
  }
}
