export type KoviRole="owner"|"admin"|"manager"|"trainer"|"finance"|"client";
export interface KoviContext{readonly userId:string;readonly workspaceId:string;readonly conversationId:string;readonly roles:readonly KoviRole[];readonly requestId:string;
  readonly apiScopes?:readonly string[]; readonly domainIdentity?: import("./contracts/kovi-domain-service.js").KoviDomainServiceIdentity; readonly explicitStudentIds?:readonly string[]
}
export interface ToolDefinition<T=any,O=unknown>{readonly name:string;readonly description:string;readonly domain:string;readonly requiresConfirmation:boolean;readonly requiredPermissions:readonly string[];readonly requiredApiScope?:string;readonly inputSchema:Record<string,unknown>;validate(input:unknown):T;execute(input:T,context:KoviContext):Promise<O>}
export interface ToolCall{readonly id:string;readonly name:string;readonly input:unknown}
export interface ModelMessage{readonly role:"system"|"user"|"assistant"|"tool";readonly content:string;readonly toolCallId?:string;readonly toolName?:string;readonly toolCalls?:readonly ToolCall[]}
export interface ModelResponse{readonly content:string;readonly inputTokens?:number;readonly outputTokens?:number;readonly provider?:string;readonly model?:string;readonly responseId?:string;readonly toolCalls?:readonly ToolCall[];readonly confirmationRequired?:{readonly id:string;readonly toolName:string;readonly input:unknown;readonly expiresAt:string}}
export interface KoviModel{generate(messages:readonly ModelMessage[],tools:readonly ToolDefinition[]):Promise<ModelResponse>}
