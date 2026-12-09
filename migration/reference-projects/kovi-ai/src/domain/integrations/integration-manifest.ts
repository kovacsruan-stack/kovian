import { z } from "zod";

export const integrationCategory = z.enum([
  "ai",
  "source_control",
  "hosting",
  "database",
  "cloud",
  "storage",
  "identity",
  "payments",
  "email",
  "messaging",
  "observability",
  "analytics",
  "project_management",
  "documentation",
  "research",
  "browser",
  "automation",
  "voice",
  "creative",
  "mobile",
  "dns",
  "secrets",
]);

export const integrationScope = z.enum(["platform", "workspace", "project", "environment"]);
export const integrationRisk = z.enum(["low", "medium", "high", "critical"]);
export const integrationOperation = z.enum(["read", "write", "execute", "deploy", "admin"]);

export const integrationManifestSchema = z.object({
  id: z.string().regex(/^[a-z0-9][a-z0-9._-]{1,99}$/),
  version: z.string().min(1).max(32),
  provider: z.string().min(1).max(100),
  displayName: z.string().min(1).max(120),
  category: integrationCategory,
  description: z.string().max(1000),
  capabilities: z.array(z.string().min(1).max(120)).min(1).max(100),
  operations: z.array(integrationOperation).min(1).max(20),
  supportedScopes: z.array(integrationScope).min(1).max(4),
  risk: integrationRisk,
  requiredSecretRefs: z.array(z.string().min(1).max(120)).max(30),
  networkHosts: z.array(z.string().min(1).max(253)).max(100),
  requiresApprovalFor: z.array(integrationOperation).max(10),
  supportsHealthCheck: z.boolean(),
});

export type IntegrationManifest = z.infer<typeof integrationManifestSchema>;
export type IntegrationScope = z.infer<typeof integrationScope>;
export type IntegrationOperation = z.infer<typeof integrationOperation>;

export interface IntegrationGrant {
  integrationId: string;
  workspaceId: string;
  projectId?: string;
  environment?: "development" | "preview" | "staging" | "production";
  scope: IntegrationScope;
  capabilities: string[];
  operations: IntegrationOperation[];
  enabled: boolean;
  approvedBy?: string;
  createdAt: string;
  updatedAt: string;
}

export interface IntegrationConnection {
  integrationId: string;
  scope: IntegrationScope;
  secretRefs: string[];
  status: "connected" | "attention" | "disabled" | "revoked";
  lastHealthCheckAt?: string;
}
