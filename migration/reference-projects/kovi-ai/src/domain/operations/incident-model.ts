export type IncidentSeverity = "low" | "medium" | "high" | "critical";

export interface KoviIncident {
  id: string;
  projectId: string;
  severity: IncidentSeverity;
  title: string;
  detectedAt: string;
  status: "open" | "investigating" | "mitigating" | "resolved" | "postmortem";
  symptoms: string[];
  affectedComponents: string[];
  proposedActions: string[];
  evidenceIds: string[];
  rollbackReference?: string;
}
