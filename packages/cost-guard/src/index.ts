export interface CostGuardPolicy {
  readonly maxRetries: number;
  readonly maxToolCalls: number;
  readonly maxAgentTurns: number;
  readonly maxQaRuns: number;
  readonly maxDeployAttempts: number;
}

export class CostGuard {
  private toolCalls = 0;
  private agentTurns = 0;
  private qaRuns = 0;
  private deployAttempts = 0;

  public constructor(private readonly policy: CostGuardPolicy) {
    for (const [name, value] of Object.entries(policy)) {
      if (!Number.isInteger(value) || value < 0) {
        throw new Error(`Invalid cost guard value: ${name}`);
      }
    }
  }

  public consumeToolCall(): void {
    this.toolCalls++;
    this.assertWithin("maxToolCalls", this.toolCalls);
  }

  public consumeAgentTurn(): void {
    this.agentTurns++;
    this.assertWithin("maxAgentTurns", this.agentTurns);
  }

  public consumeQaRun(): void {
    this.qaRuns++;
    this.assertWithin("maxQaRuns", this.qaRuns);
  }

  public consumeDeploymentAttempt(): void {
    this.deployAttempts++;
    this.assertWithin("maxDeployAttempts", this.deployAttempts);
  }

  private assertWithin(
    key: keyof CostGuardPolicy,
    actual: number,
  ): void {
    if (actual > this.policy[key]) {
      throw new Error(`KOVI cost guard exceeded: ${key}`);
    }
  }
}
