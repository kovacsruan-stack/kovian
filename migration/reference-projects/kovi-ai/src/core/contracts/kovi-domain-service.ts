import type { KoviContext } from "../types.js";

export type KoviDomain = "fitness" | "finance" | "business";

export interface KoviDomainServiceIdentity {
  readonly service: string;
  readonly domain: KoviDomain;
  readonly workspaceId: string;
  readonly userId: string;
  readonly permissions: readonly string[];
  readonly allowedTools: readonly string[];
  readonly issuedAt: string;
  readonly expiresAt: string;
  readonly nonce: string;
  readonly signature: string;
}

export interface KoviDomainToolRequest {
  readonly identity: KoviDomainServiceIdentity;
  readonly tool: string;
  readonly input: unknown;
}

export interface KoviDomainToolContext {
  readonly koviContext: KoviContext;
  readonly identity: KoviDomainServiceIdentity;
}
