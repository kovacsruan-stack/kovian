export type ProjectLifecycleStatus =
  | "intake" | "requirements" | "specification" | "architecture" | "provisioning"
  | "implementing" | "verifying" | "review" | "preview" | "staging"
  | "awaiting_release" | "deploying" | "observing" | "delivered" | "maintenance"
  | "failed" | "cancelled";

export type ProjectEnvironment = "development" | "preview" | "staging" | "production";

export interface KoviProjectRef {
  id: string;
  workspaceId: string;
  ownerId: string;
  name: string;
  slug: string;
  lifecycleStatus: ProjectLifecycleStatus;
  blueprintId?: string;
  blueprintVersion?: string;
  repositoryFullName?: string;
  defaultBranch?: string;
  environments: ProjectEnvironment[];
  createdAt: string;
  updatedAt: string;
}

export interface ProjectIsolationContext {
  workspaceId: string;
  projectId: string;
  actorId: string;
  capabilities: string[];
}

export interface ProjectEvidenceRef {
  id: string;
  projectId: string;
  kind: "requirement" | "specification" | "architecture" | "change" | "verification"
    | "security" | "approval" | "ci" | "deployment" | "release" | "rollback" | "delivery";
  uri: string;
  createdAt: string;
}

export function isProductionEnvironment(environment: ProjectEnvironment): boolean {
  return environment === "production";
}
