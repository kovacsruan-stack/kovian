import type { IntegrationManifest, IntegrationOperation, IntegrationScope } from "./integration-manifest.js";

export interface IntegrationPolicyContext {
  workspaceId: string;
  projectId?: string;
  environment?: "development" | "preview" | "staging" | "production";
  grantedScope: IntegrationScope;
  allowedCapabilities: string[];
  allowedOperations: IntegrationOperation[];
  approved: boolean;
}

export function canUseIntegration(
  manifest: IntegrationManifest,
  operation: IntegrationOperation,
  capability: string,
  context: IntegrationPolicyContext,
): boolean {
  if (!manifest.operations.includes(operation)) return false;
  if (!manifest.capabilities.includes(capability)) return false;
  if (!manifest.supportedScopes.includes(context.grantedScope)) return false;
  if (!context.allowedCapabilities.includes(capability)) return false;
  if (!context.allowedOperations.includes(operation)) return false;
  if (context.environment === "production" && manifest.requiresApprovalFor.includes(operation) && !context.approved) {
    return false;
  }
  return true;
}
