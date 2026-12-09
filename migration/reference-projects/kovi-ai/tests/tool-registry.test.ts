import { describe, expect, it } from "vitest";
import { InMemoryToolRegistry } from "../src/tools/tool-registry.js";

const toolBase={inputSchema:{type:"object"},validate:(input:unknown)=>input};

describe("InMemoryToolRegistry", () => {
  it("registers and retrieves tools by unique name", () => {
    const registry = new InMemoryToolRegistry();
    const tool = {
      name: "fitness.read",
      description: "Read fitness data",
      domain: "fitness",
      requiresConfirmation: false,
      requiredPermissions: ["fitness.read"],
      ...toolBase,
      execute: async () => ({ ok: true })
    };
    registry.register(tool);
    expect(registry.get("fitness.read")).toBe(tool);
    expect(registry.list()).toHaveLength(1);
  });

  it("rejects duplicate tool names", () => {
    const registry = new InMemoryToolRegistry();
    const tool = {
      name: "fitness.read",
      description: "Read fitness data",
      domain: "fitness",
      requiresConfirmation: false,
      requiredPermissions: [],
      ...toolBase,
      execute: async () => ({ ok: true })
    };
    registry.register(tool);
    expect(() => registry.register(tool)).toThrow("Duplicate KOVI tool: fitness.read");
  });
});
