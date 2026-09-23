export type KoviTaskPhase =
  | "idea"
  | "requirements"
  | "architecture"
  | "implementation"
  | "validation"
  | "qa"
  | "security"
  | "deployment"
  | "smoke-test"
  | "documentation"
  | "portfolio"

export interface KoviRuntimeTask {
  id: string
  phase: KoviTaskPhase
  prompt: string
  repository?: string
  metadata?: Record<string, string>
}

export interface KoviRuntimeEvent {
  type: "task.started" | "task.completed" | "task.failed" | "tool.started" | "tool.completed"
  taskId: string
  timestamp: string
  data?: Record<string, unknown>
}

export interface KoviToolRequest {
  name: string
  arguments: Record<string, unknown>
  approved: boolean
}

export interface KoviToolResult {
  ok: boolean
  output?: unknown
  error?: string
}

export interface KoviRuntimePolicy {
  maxRetries: number
  maxToolCalls: number
  maxAgentTurns: number
}

export class KoviRuntime {
  private readonly toolCalls = new Map<string, number>()
  private readonly retries = new Map<string, number>()

  constructor(private readonly policy: KoviRuntimePolicy) {}

  recordToolCall(taskId: string): void {
    const next = (this.toolCalls.get(taskId) ?? 0) + 1
    if (next > this.policy.maxToolCalls) {
      throw new Error(`Cost Guard: tool-call budget exceeded for task ${taskId}`)
    }
    this.toolCalls.set(taskId, next)
  }

  recordRetry(taskId: string): void {
    const next = (this.retries.get(taskId) ?? 0) + 1
    if (next > this.policy.maxRetries) {
      throw new Error(`Cost Guard: retry budget exceeded for task ${taskId}`)
    }
    this.retries.set(taskId, next)
  }
}
