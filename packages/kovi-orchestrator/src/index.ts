export type TaskStatus = "pending" | "running" | "passed" | "failed" | "blocked";

export interface KoviTask {
  readonly id: string;
  readonly projectId: string;
  readonly goal: string;
  readonly status: TaskStatus;
  readonly retryCount: number;
}

export interface KoviAgent {
  readonly id: string;
  readonly role:
    | "architect"
    | "builder"
    | "reviewer"
    | "qa"
    | "security"
    | "devops"
    | "portfolio";
}

export interface QualityGateResult {
  readonly status: "passed" | "failed" | "blocked";
  readonly checks: readonly string[];
  readonly failures: readonly string[];
  readonly evidence: readonly string[];
}

export interface KoviOrchestratorPolicy {
  readonly maxRetries: number;
  readonly maxToolCalls: number;
  readonly maxAgentTurns: number;
}

export class KoviOrchestrator {
  public constructor(private readonly policy: KoviOrchestratorPolicy) {
    if (policy.maxRetries < 0 || policy.maxToolCalls <= 0 || policy.maxAgentTurns <= 0) {
      throw new Error("Invalid KOVI orchestration policy.");
    }
  }

  public canRetry(task: KoviTask): boolean {
    return task.retryCount < this.policy.maxRetries;
  }
}
