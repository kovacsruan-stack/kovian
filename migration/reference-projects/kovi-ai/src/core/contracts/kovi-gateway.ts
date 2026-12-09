import type { ModelMessage, ModelResponse } from "../types.js";

export type KoviGatewayMessage = Pick<ModelMessage, "role" | "content"> & {
  role: "user" | "assistant";
};

export interface KoviGatewayContext {
  readonly domain: string;
  readonly capability: string;
  readonly data: Record<string, unknown>;
}

export interface KoviGatewayRequest {
  readonly workspaceId: string;
  readonly conversationId: string;
  readonly userId: string;
  readonly messages: readonly KoviGatewayMessage[];
  readonly context?: KoviGatewayContext;
  readonly domainIdentity?: import("./kovi-domain-service.js").KoviDomainServiceIdentity;
}

export interface KoviGatewayResponse {
  readonly response: ModelResponse;
  readonly requestId: string;
  readonly brain: "kovi";
}
