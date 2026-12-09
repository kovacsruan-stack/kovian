import type { KoviAgentRole } from "./kovi-agent-roles.js";
import type { KoviProjectPhase } from "./kovi-project-pipeline.js";
import type { KoviEvidence } from "./kovi-quality-gate.js";
import type { KoviExecutionContext } from "./kovi-execution-context.js";
import { sanitizeKoviMetadata } from "./kovi-context-sanitizer.js";

export interface KoviRecoveryState {
  version: 1;
  taskId: string;
  projectId?: string;
  role: KoviAgentRole;
  phase: KoviProjectPhase;
  usage: KoviExecutionContext["usage"];
  evidence: KoviEvidence[];
  metadata: Record<string, unknown>;
  status: "RUNNING" | "BLOCKED" | "COMPLETED" | "FAILED";
  updatedAt: string;
}

export function serializeRecoveryState(
  context: KoviExecutionContext,
  status: KoviRecoveryState["status"] = "RUNNING",
): KoviRecoveryState {
  return {
    version: 1,
    taskId: context.taskId,
    projectId: context.projectId,
    role: context.role,
    phase: context.phase,
    usage: { ...context.usage },
    evidence: [...context.evidence],
    metadata: sanitizeKoviMetadata(context.metadata),
    status,
    updatedAt: new Date().toISOString(),
  };
}
