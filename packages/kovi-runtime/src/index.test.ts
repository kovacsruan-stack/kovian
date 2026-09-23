import { describe, expect, it } from "vitest"
import { KoviRuntime } from "./index"

describe("KoviRuntime", () => {
  it("blocks tool calls after the configured budget", () => {
    const runtime = new KoviRuntime({ maxRetries: 2, maxToolCalls: 1, maxAgentTurns: 3 })

    runtime.recordToolCall("task-1")

    expect(() => runtime.recordToolCall("task-1")).toThrow(
      "Cost Guard: tool-call budget exceeded for task task-1",
    )
  })

  it("blocks retries after the configured budget", () => {
    const runtime = new KoviRuntime({ maxRetries: 1, maxToolCalls: 3, maxAgentTurns: 3 })

    runtime.recordRetry("task-1")

    expect(() => runtime.recordRetry("task-1")).toThrow(
      "Cost Guard: retry budget exceeded for task task-1",
    )
  })
})
