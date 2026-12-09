import { describe, expect, it, vi } from "vitest";
import { createLocalCodeTools } from "../src/domain/tools/local-code-tools.js";

describe("local code tools", () => {
  const workspace = {
    readTree: vi.fn().mockResolvedValue(["src/index.ts"]),
    readFile: vi.fn().mockResolvedValue({ path: "src/index.ts", content: "ok", size: 2 }),
    apply: vi.fn().mockResolvedValue("C:/workspace/repo"),
    commitPush: vi.fn().mockResolvedValue({ commitSha: "abc123", branch: "main", pushed: true }),
    runChecks: vi.fn().mockResolvedValue({ state: "success", conclusion: "success", results: [] }),
  } as never;

  it("registers a complete governed code tool surface", () => {
    const tools = createLocalCodeTools(workspace);
    expect(tools.map(tool => tool.name)).toEqual([
      "code.workspace_tree",
      "code.read_file",
      "code.apply_files",
      "code.commit_push",
      "code.run_checks",
    ]);
  });

  it("requires confirmation for mutations and checks", () => {
    const tools = createLocalCodeTools(workspace);
    expect(tools.find(tool => tool.name === "code.read_file")?.requiresConfirmation).toBe(false);
    expect(tools.find(tool => tool.name === "code.apply_files")?.requiresConfirmation).toBe(true);
    expect(tools.find(tool => tool.name === "code.commit_push")?.requiresConfirmation).toBe(true);
    expect(tools.find(tool => tool.name === "code.run_checks")?.requiresConfirmation).toBe(true);
  });

  it("delegates validated reads and mutations to the workspace adapter", async () => {
    const tools = createLocalCodeTools(workspace)
    await tools.find(tool => tool.name === "code.workspace_tree")!.execute({ repository: "owner/repo", branch: "main" }, {} as never)
    await tools.find(tool => tool.name === "code.read_file")!.execute({ repository: "owner/repo", path: "src/index.ts" }, {} as never)
    expect(workspace.readTree).toHaveBeenCalledWith("owner/repo", "main")
    expect(workspace.readFile).toHaveBeenCalledWith("owner/repo", "src/index.ts")
  })

  it("validates protected command inputs before execution", () => {
    const tool = createLocalCodeTools(workspace).find(item => item.name === "code.run_checks")!;
    expect(() => tool.validate({ repository: "owner/repo", commands: [{ command: "npm test", args: [] }] })).toThrow();
    expect(() => tool.validate({ repository: "owner/repo", commands: [{ command: "npm", args: ["install", "some-package"] }] })).toThrow();
    expect(() => tool.validate({ repository: "owner/repo", commands: [{ command: "npx", args: ["unknown-tool"] }] })).toThrow();
    expect(() => tool.validate({ repository: "owner/repo", commands: [{ command: "npm", args: ["run", "test"] }] })).not.toThrow();
  });

  it("keeps workspace and branch inputs constrained", () => {
    const tools = createLocalCodeTools(workspace);
    const tree = tools.find(item => item.name === "code.workspace_tree")!;
    const commit = tools.find(item => item.name === "code.commit_push")!;
    expect(() => tree.validate({ repository: "owner/repo", branch: "../main" })).toThrow();
    expect(() => commit.validate({ repository: "owner/repo", branch: "../main", message: "update" })).toThrow();
  });
  });
});
