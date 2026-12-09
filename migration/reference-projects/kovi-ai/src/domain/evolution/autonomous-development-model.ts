export type AutonomousRunStatus =
  | "QUEUED"
  | "RUNNING"
  | "VERIFYING"
  | "REPAIRING"
  | "SUCCEEDED"
  | "FAILED"
  | "BLOCKED"
  | "CANCELLED";

export type AutonomousAction = "IMPLEMENT" | "NOOP" | "BLOCKED";

export interface AutonomousPatch {
  path: string;
  content: string;
}

export interface AutonomousDecision {
  action: AutonomousAction;
  summary: string;
  reason?: string;
  files?: AutonomousPatch[];
}

export interface AutonomousRunRecord {
  id: string;
  workspaceId: string;
  projectId: string;
  repository: string;
  baseRef: string;
  branch: string;
  status: AutonomousRunStatus;
  cycle: number;
  maxCycles: number;
  commitSha?: string;
  agentExecutionId?: string;
  lastError?: string;
}
