export type AgentSpecialty =
  | "architect"
  | "developer"
  | "frontend"
  | "backend"
  | "database"
  | "security"
  | "devops"
  | "qa"
  | "research"
  | "product"
  | "design"
  | "data"
  | "finance"
  | "operations";

export interface KoviAgentDefinition {
  id: string;
  version: string;
  name: string;
  specialty: AgentSpecialty;
  description: string;
  capabilities: string[];
  requiredPermissions: string[];
  allowedTools: string[];
  maxConcurrentTasks: number;
  enabled: boolean;
}

export interface AgentAssignment {
  agentId: string;
  projectId: string;
  taskId?: string;
  objective: string;
  status: "queued" | "running" | "blocked" | "completed" | "failed" | "cancelled";
  evidenceIds: string[];
}
