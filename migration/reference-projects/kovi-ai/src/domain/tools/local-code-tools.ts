import { z } from "zod";
import type { ToolDefinition } from "../../core/types.js";
import type { KoviContext } from "../../core/types.js";
import type { LocalWorkspaceAdapter } from "../../infrastructure/local/local-workspace-adapter.js";

const input = (schema: Record<string, unknown>) => ({ type: "object", properties: schema, additionalProperties: false });
const checkCommand = z.object({
  command: z.enum(["npm","npx","pnpm","yarn","mvn","./mvnw","gradle","./gradlew"]),
  args: z.array(z.string().max(500)).max(30),
}).superRefine((value, ctx) => {
  const first = value.args[0] ?? "";
  const safeSubcommands = new Set(["test","run","build","check","lint","typecheck","verify","clean","compile","package"]);
  if (value.command === "npm" || value.command === "pnpm" || value.command === "yarn") {
    if (!safeSubcommands.has(first)) ctx.addIssue({code:z.ZodIssueCode.custom,message:"Package-manager command is not approved for governed checks."});
    if (first === "run" && !/^[A-Za-z0-9:_-]{1,80}$/.test(value.args[1] ?? "")) ctx.addIssue({code:z.ZodIssueCode.custom,message:"Invalid package script name."});
  } else if (value.command === "npx") {
    if (!["tsc","vitest","vite"].includes(first)) ctx.addIssue({code:z.ZodIssueCode.custom,message:"npx executable is not approved."});
  } else if (!safeSubcommands.has(first)) {
    ctx.addIssue({code:z.ZodIssueCode.custom,message:"Build-tool command is not approved for governed checks."});
  }
});

export function createLocalCodeTools(workspace: LocalWorkspaceAdapter): ToolDefinition[] {
  const repo = z.string().regex(/^[A-Za-z0-9._-]+\/[A-Za-z0-9._-]+$/).max(200);
  const gitRef = z.string().regex(/^[A-Za-z0-9._\/-]{1,255}$/).refine(value => !value.startsWith("/") && !value.endsWith("/") && !value.includes(".."), "Invalid branch reference.");
  return [
    {
      name: "code.workspace_tree",
      description: "Inspect the tracked file tree of an allowlisted local development repository.",
      domain: "development",
      requiresConfirmation: false,
      requiredPermissions: ["development.read"],
      requiredApiScope: "dev:read",
      inputSchema: input({ repository: { type: "string" }, branch: { type: "string" } }),
      validate: value => z.object({ repository: repo, branch: gitRef }).parse(value),
      execute: (value) => workspace.readTree(value.repository, value.branch),
    },
    {
      name: "code.read_file",
      description: "Read a file from an allowlisted local development repository. Paths are confined to the repository.",
      domain: "development",
      requiresConfirmation: false,
      requiredPermissions: ["development.read"],
      requiredApiScope: "dev:read",
      inputSchema: input({ repository: { type: "string" }, path: { type: "string" } }),
      validate: value => z.object({ repository: repo, path: z.string().min(1).max(1000) }).parse(value),
      execute: (value) => workspace.readFile(value.repository, value.path),
    },
    {
      name: "code.apply_files",
      description: "Apply reviewed file contents to an allowlisted local repository. Requires explicit confirmation.",
      domain: "development",
      requiresConfirmation: true,
      requiredPermissions: ["development.write"],
      requiredApiScope: "dev:write",
      inputSchema: input({ repository: { type: "string" }, files: { type: "array" } }),
      validate: value => z.object({
        repository: repo,
        files: z.array(z.object({ path: z.string().min(1).max(1000), content: z.string().max(2000000) })).min(1).max(100),
      }).parse(value),
      execute: (value) => workspace.apply(value.repository, value.files),
    },
    {
      name: "code.commit_push",
      description: "Commit and attempt to push an already-reviewed local development change. Requires explicit confirmation.",
      domain: "development",
      requiresConfirmation: true,
      requiredPermissions: ["development.write"],
      requiredApiScope: "dev:write",
      inputSchema: input({ repository: { type: "string" }, branch: { type: "string" }, message: { type: "string" } }),
      validate: value => z.object({
        repository: repo,
        branch: gitRef,
        message: z.string().min(1).max(200),
      }).parse(value),
      execute: (value) => workspace.commitPush(value.repository, value.branch, value.message),
    },
    {
      name: "code.run_checks",
      description: "Run an allowlisted set of development checks in the local repository and return bounded results.",
      domain: "development",
      requiresConfirmation: true,
      requiredPermissions: ["development.write"],
      requiredApiScope: "dev:write",
      inputSchema: input({ repository: { type: "string" }, commands: { type: "array" } }),
      validate: value => z.object({
        repository: repo,
        commands: z.array(checkCommand).min(1).max(10),
      }).parse(value),
      execute: (value) => workspace.runChecks(value.repository, value.commands),
    },
  ] as ToolDefinition[];
}
