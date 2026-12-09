import type { KoviContext } from "../../core/types.js";
import type { AgentExecutionInput, AgentExecutionPort, AgentExecutionResult } from "../../application/agents/agent-execution-port.js";

export class OpenHandsAgentExecutionClient implements AgentExecutionPort {
  constructor(private readonly baseUrl: string, private readonly apiKey: string, private readonly enabled: boolean) {}

  async execute(context: KoviContext, input: AgentExecutionInput): Promise<AgentExecutionResult> {
    if (!this.enabled) {
      return { executionId: crypto.randomUUID(), accepted: true, provider: "local" };
    }
    if (!this.apiKey) throw new Error("OpenHands bridge API key is required when enabled.");

    const response = await fetch(this.baseUrl.replace(/\/+$/, "") + "/v1/agents/execute", {
      method: "POST",
      headers: {
        "content-type": "application/json",
        "authorization": "Bearer " + this.apiKey,
        "x-kovi-workspace-id": context.workspaceId,
      },
      body: JSON.stringify({
        task: input.task,
        repository: input.repository,
        branch: input.branch,
        metadata: input.metadata ?? {},
        workspaceId: context.workspaceId,
        userId: context.userId,
        requestId: context.requestId,
      }),
    });

    if (!response.ok) throw new Error("OpenHands bridge rejected task: HTTP " + response.status);
    const body = await response.json() as { executionId?: string };
    return {
      executionId: body.executionId ?? crypto.randomUUID(),
      accepted: true,
      provider: "openhands",
    };
  }
}
