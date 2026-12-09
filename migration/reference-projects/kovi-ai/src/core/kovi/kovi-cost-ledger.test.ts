import { describe, expect, it } from "vitest";
import { addKoviCost, remainingKoviBudget } from "./kovi-cost-ledger.js";

describe("KOVI cost ledger", () => {
  it("rejects negative, fractional, and non-finite counters", () => {
    const empty = { toolCalls: 0, retries: 0, turns: 0, costUnits: 0, browserRuns: 0, deployAttempts: 0 };
    expect(() => addKoviCost(empty, { toolCalls: -1 })).toThrow(RangeError);
    expect(() => addKoviCost(empty, { retries: 1.5 })).toThrow(RangeError);
    expect(() => addKoviCost(empty, { costUnits: Number.POSITIVE_INFINITY })).toThrow(RangeError);
    expect(() => remainingKoviBudget({ ...empty, turns: -1 }, empty)).toThrow(RangeError);
  });

  it("accumulates execution usage and calculates remaining budget", () => {
    const ledger = addKoviCost(
      { toolCalls: 0, retries: 0, turns: 0, costUnits: 0, browserRuns: 0, deployAttempts: 0 },
      { toolCalls: 3, costUnits: 8 },
    );
    expect(ledger.toolCalls).toBe(3);
    expect(remainingKoviBudget(ledger, {
      toolCalls: 10, retries: 2, turns: 5, costUnits: 20, browserRuns: 2, deployAttempts: 1,
    })).toMatchObject({ toolCalls: 7, costUnits: 12 });
  });

  it("rejects arithmetic overflow in accumulated usage", () => {
    const ledger = { toolCalls: Number.MAX_SAFE_INTEGER, retries: 0, turns: 0, costUnits: 0, browserRuns: 0, deployAttempts: 0 }
    expect(() => addKoviCost(ledger, { toolCalls: 1 })).toThrow(RangeError)
    expect(() => addKoviCost({ ...ledger, costUnits: Number.MAX_VALUE }, { costUnits: Number.MAX_VALUE })).toThrow(RangeError)
  });

  it("rejects incomplete runtime ledger objects", () => {
    const empty = { toolCalls: 0, retries: 0, turns: 0, costUnits: 0, browserRuns: 0, deployAttempts: 0 }
    expect(() => remainingKoviBudget({ toolCalls: 0 } as never, empty)).toThrow(RangeError)
    expect(() => remainingKoviBudget(empty, { ...empty, retries: undefined } as never)).toThrow(RangeError)
  });
});
