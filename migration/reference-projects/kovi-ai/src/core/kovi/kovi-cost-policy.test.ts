import { describe, expect, it } from "vitest";
import { koviCostPolicyUsageRatio } from "./kovi-cost-policy.js";

describe("KOVI cost policy utilization", () => {
  it("reports the highest consumed budget dimension", () => {
    expect(koviCostPolicyUsageRatio({ toolCalls: 40, maxCostUnits: 90 } as any)).toBe(0.9);
  });
});
