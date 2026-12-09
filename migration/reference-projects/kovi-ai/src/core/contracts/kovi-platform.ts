export type KoviRiskLevel = "LOW" | "MEDIUM" | "HIGH" | "CRITICAL";

export interface KoviToolDescriptor {
  name: string;
  description: string;
  domain: string;
  requiresConfirmation: boolean;
  risk: KoviRiskLevel;
  requiredPermissions: readonly string[];
  requiredApiScope?: string;
}

export interface KoviAgentDefinition {
  id: string;
  version: string;
  name: string;
  description: string;
  capabilities: readonly string[];
  defaultTools: readonly string[];
  systemPrompt?: string;
  risk: KoviRiskLevel;
  enabled: boolean;
}

export interface KoviIntegrationDefinition {
  id: string;
  version: string;
  name: string;
  description: string;
  executor: "n8n" | "native" | "webhook";
  capabilities: readonly string[];
  operations: readonly string[];
  risk: KoviRiskLevel;
  requiresConfirmation: boolean;
  enabled: boolean;
}

export interface KoviJobDefinition {
  id: string;
  type: string;
  status: "QUEUED" | "RUNNING" | "SUCCEEDED" | "FAILED" | "CANCELLED";
  workspaceId: string;
  userId: string;
  createdAt: string;
  startedAt?: string;
  finishedAt?: string;
  result?: unknown;
  error?: string;
}

export interface KoviEvent<T = unknown> {
  id: string;
  type: string;
  version: number;
  occurredAt: string;
  workspaceId: string;
  actorId: string;
  correlationId: string;
  payload: T;
}

export interface KoviIntegrationExecution {
  executionId: string;
  integrationId: string;
  operation: string;
  status: "ACCEPTED" | "SUCCEEDED" | "FAILED" | "REQUIRES_APPROVAL";
  workspaceId: string;
  userId: string;
  startedAt: string;
  finishedAt?: string;
  externalExecutionId?: string;
  error?: string;
}
