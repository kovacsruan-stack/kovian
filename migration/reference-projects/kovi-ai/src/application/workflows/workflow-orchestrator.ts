import type { KoviContext } from "../../core/types.js";

export type WorkflowStartInput = {
  workflowId: string;
  payload: unknown;
  taskQueue?: string;
  executionId?: string;
};

export type WorkflowRun = {
  executionId: string;
  accepted: boolean;
  provider: "local" | "temporal";
};

export interface WorkflowOrchestrator {
  start(context: KoviContext, input: WorkflowStartInput): Promise<WorkflowRun>;
}
