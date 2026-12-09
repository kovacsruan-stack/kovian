import type { KoviContext } from "../../core/types.js";

export type AgentExecutionInput = {
  task: string;
  repository: string;
  branch?: string;
  metadata?: Record<string, unknown>;
};

export type AgentExecutionResult = {
  executionId: string;
  accepted: boolean;
  provider: "local" | "openhands";
};

export interface AgentExecutionPort {
  execute(context: KoviContext, input: AgentExecutionInput): Promise<AgentExecutionResult>;
}
