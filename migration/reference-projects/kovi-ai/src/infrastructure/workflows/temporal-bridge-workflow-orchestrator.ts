import type { KoviContext } from "../../core/types.js";
import type { WorkflowOrchestrator, WorkflowRun, WorkflowStartInput } from "../../application/workflows/workflow-orchestrator.js";

export class TemporalBridgeWorkflowOrchestrator implements WorkflowOrchestrator {
  constructor(
    private readonly baseUrl: string,
    private readonly apiKey: string,
    private readonly enabled: boolean,
  ) {}

  async start(context: KoviContext, input: WorkflowStartInput): Promise<WorkflowRun> {
    if (!this.enabled) {
      return { executionId: input.executionId ?? crypto.randomUUID(), accepted: true, provider: "local" };
    }
    if (!this.apiKey) throw new Error("Temporal bridge API key is required when enabled.");

    const response = await fetch(this.baseUrl.replace(/\/+$/, "") + "/v1/workflows/start", {
      method: "POST",
      headers: {
        "content-type": "application/json",
        "authorization": "Bearer " + this.apiKey,
        "x-kovi-workspace-id": context.workspaceId,
      },
      body: JSON.stringify({
        workflowId: input.workflowId,
        executionId: input.executionId,
        taskQueue: input.taskQueue,
        payload: input.payload,
        workspaceId: context.workspaceId,
        userId: context.userId,
        requestId: context.requestId,
      }),
    });

    if (!response.ok) throw new Error("Temporal bridge rejected workflow: HTTP " + response.status);
    const body = await response.json() as { executionId?: string };
    return {
      executionId: body.executionId ?? input.executionId ?? crypto.randomUUID(),
      accepted: true,
      provider: "temporal",
    };
  }
}
