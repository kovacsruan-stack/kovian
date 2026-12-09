export type RequirementPriority = "low" | "medium" | "high" | "critical";

export interface ProjectRequirement {
  id: string;
  projectId: string;
  title: string;
  description: string;
  priority: RequirementPriority;
  acceptanceCriteria: string[];
  dependencies: string[];
  source: "client" | "discovery" | "system";
  status: "draft" | "approved" | "implemented" | "rejected";
}

export interface ProjectSpecification {
  projectId: string;
  version: number;
  summary: string;
  requirements: ProjectRequirement[];
  functionalAreas: string[];
  integrations: string[];
  nonFunctionalRequirements: string[];
  assumptions: string[];
  risks: string[];
  approved: boolean;
  createdAt: string;
  updatedAt: string;
}
