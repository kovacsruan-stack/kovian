#!/usr/bin/env node
import fs from "node:fs";
import path from "node:path";
import { spawnSync } from "node:child_process";
import { fileURLToPath } from "node:url";

const REQUIRED_BRANCH = process.env.KOVIAN_REQUIRED_BRANCH || "feat/local-dev-orchestration";
const DEFAULT_ROOT = process.env.KOVIAN_WORKSPACE_ROOT || "D:\\GitHub";
const REPOS = [
  { id: "KOVIAN", dir: "kovian" },
  { id: "kovi-ai", dir: "kovi-ai" },
  { id: "kovian-fitness", dir: "kovian-fitness" },
  { id: "kovian-finance", dir: "kovian-finance" }
];

const here = path.dirname(fileURLToPath(import.meta.url));

function run(command, args, cwd, options = {}) {
  const result = spawnSync(command, args, {
    cwd,
    encoding: "utf8",
    shell: false,
    windowsHide: true,
    timeout: options.timeout ?? 120000,
    stdio: options.capture === false ? "inherit" : ["ignore", "pipe", "pipe"]
  });
  return {
    code: result.status ?? 1,
    stdout: result.stdout?.trim() ?? "",
    stderr: result.stderr?.trim() ?? "",
    timedOut: Boolean(result.error?.code === "ETIMEDOUT")
  };
}

function git(repo, args) {
  return run("git", ["-C", repo, ...args], repo, { timeout: 30000 });
}

function findRoot() {
  const candidates = [];
  if (process.env.KOVIAN_WORKSPACE_ROOT) candidates.push(path.resolve(process.env.KOVIAN_WORKSPACE_ROOT));
  candidates.push(path.resolve(DEFAULT_ROOT));
  let cursor = here;
  for (let i = 0; i < 6; i += 1) {
    candidates.push(cursor);
    candidates.push(path.dirname(cursor));
    cursor = path.dirname(cursor);
  }
  for (const candidate of [...new Set(candidates)]) {
    if (REPOS.every((r) => fs.existsSync(path.join(candidate, r.dir, ".git")))) return candidate;
  }
  return null;
}

function fetchRepo(root, item) {
  const repo = path.join(root, item.dir);
  if (!fs.existsSync(path.join(repo, ".git"))) return { id: item.id, skipped: true, detail: "repository not found" };
  const result = git(repo, ["fetch", "--prune", "origin", REQUIRED_BRANCH]);
  return {
    id: item.id,
    code: result.code,
    ok: result.code === 0,
    detail: result.stderr || result.stdout || "fetch completed"
  };
}

function fetchAll(root) {
  return REPOS.map((item) => fetchRepo(root, item));
}

function repoState(root, item) {
  const repo = path.join(root, item.dir);
  const branch = git(repo, ["branch", "--show-current"]);
  const status = git(repo, ["status", "--porcelain=v1"]);
  const sha = git(repo, ["rev-parse", "HEAD"]);
  return {
    ...item,
    path: repo,
    exists: fs.existsSync(repo),
    branch: branch.stdout || null,
    sha: sha.stdout || null,
    dirty: Boolean(status.stdout),
    status: status.stdout ? status.stdout.split("\n").slice(0, 50) : []
  };
}

function writeReport(root, report) {
  const dir = path.join(root, "kovian", "artifacts", "local-validation");
  fs.mkdirSync(dir, { recursive: true });
  const stamp = new Date().toISOString().replaceAll(":", "-");
  fs.writeFileSync(path.join(dir, "latest.json"), JSON.stringify(report, null, 2));
  fs.writeFileSync(path.join(dir, `run-${stamp}.json`), JSON.stringify(report, null, 2));
  if (report.failed.length) {
    const lines = [
      "# KOVIAN Local Validation Error Report", "",
      `Generated: ${report.generatedAt}`,
      `Workspace: ${root}`,
      `Required branch: ${REQUIRED_BRANCH}`, "",
      "## Failed checks", "",
      ...report.failed.map((x) => `- **${x.name}**: ${x.detail}`), "",
      "## Repository state", "",
      ...report.repositories.map((r) => `- ${r.id}: branch=${r.branch ?? "unknown"}, sha=${r.sha ?? "unknown"}, dirty=${r.dirty}`),
      "", "## Safety", "",
      "This report never authorizes production mutation, branch changes, merges or deployment."
    ];
    fs.writeFileSync(path.join(dir, "ERROR_REPORT.md"), lines.join("\n"));
  }
}

function compose(root, repoDir) {
  const repo = path.join(root, repoDir);
  const candidates = [
    path.join(repo, "docker-compose.local.yml"),
    path.join(repo, "docker", "docker-compose-local.yml")
  ];
  const composeFile = candidates.find((file) => fs.existsSync(file));
  if (!composeFile) {
    return { skipped: true, detail: "No supported local Docker Compose file found." };
  }
  const composeDir = path.dirname(composeFile);
  const result = run("docker", ["compose", "--progress", "plain", "-f", composeFile, "up", "-d", "--build"], composeDir, { timeout: 900000 });
  let detail = result.stderr || result.stdout;
  if (result.code !== 0 && repoDir === "kovi-ai") {
    const npm = process.platform === "win32" ? "npm.cmd" : "npm";
    const candidates = [
      { label: "npm build", command: npm, args: ["run", "build", "--", "--pretty", "false"] },
      { label: "tsc direct", command: process.platform === "win32" ? "node.exe" : "node", args: ["node_modules/typescript/bin/tsc", "--noEmit", "--pretty", "false"] },
      { label: "npm typecheck", command: npm, args: ["run", "typecheck", "--", "--pretty", "false"] }
    ];
    const diagnostics = [];
    for (const candidate of candidates) {
      const diagnostic = run(candidate.command, candidate.args, repo, { timeout: 300000 });
      diagnostics.push(`[${candidate.label}] exit=${diagnostic.code}\n${diagnostic.stderr || diagnostic.stdout || "(no output)"}`);
      if ((diagnostic.stderr || diagnostic.stdout).trim()) break;
    }
    detail += "\n\nLOCAL KOVI BUILD DIAGNOSTICS:\n" + diagnostics.join("\n\n");
  }
  return { skipped: false, code: result.code, detail };
}

function health(url, timeoutMs = 120000) {
  const deadline = Date.now() + timeoutMs;
  while (Date.now() < deadline) {
    const result = spawnSync(process.platform === "win32" ? "powershell.exe" : "curl", process.platform === "win32"
      ? ["-NoProfile", "-Command", `try { Invoke-WebRequest -UseBasicParsing -TimeoutSec 5 '${url}' | Out-Null; exit 0 } catch { exit 1 }`]
      : ["-fsS", "--max-time", "5", url], { encoding: "utf8", windowsHide: true, timeout: 10000 });
    if (result.status === 0) return true;
    const waitUntil = Date.now() + 2000;
    while (Date.now() < waitUntil) {}
  }
  return false;
}

function validate(root, states) {
  const failed = [];
  for (const state of states) {
    if (!state.exists) failed.push({ name: `${state.id}:repository`, detail: "Repository not found." });
    if (state.branch !== REQUIRED_BRANCH) failed.push({ name: `${state.id}:branch`, detail: `Expected ${REQUIRED_BRANCH}, found ${state.branch ?? "unknown"}.` });
  }

  const checks = [
    ["KOVI AI health", "http://localhost:3003/health"],
    ["KOVIAN Fitness health", "http://localhost:8081/health"],
    ["KOVIAN Finance health", "http://localhost:8082/actuator/health"]
  ];
  for (const [name, url] of checks) {
    if (!health(url)) failed.push({ name, detail: `Health endpoint unavailable: ${url}` });
  }

  const kovi = path.join(root, "kovi-ai");
  if (fs.existsSync(path.join(kovi, "package.json"))) {
    for (const command of [["npm", ["run", "typecheck"]], ["npm", ["run", "lint"]], ["npm", ["run", "test"]], ["npm", ["run", "build"]]]) {
      const r = run(command[0], command[1], kovi, { timeout: 900000 });
      if (r.code !== 0) failed.push({ name: `KOVI AI: ${command[1].join(" ")}`, detail: r.stderr || r.stdout || (r.timedOut ? "command timed out" : "command failed") });
    }
  }

  for (const id of ["kovian-fitness", "kovian-finance"]) {
    const repo = path.join(root, id);
    if (fs.existsSync(path.join(repo, "pom.xml"))) {
      const mvnw = process.platform === "win32" ? "mvnw.cmd" : "./mvnw";
      const args = ["-B", "test"];
      const r = run(mvnw, args, repo, { timeout: 1200000 });
      if (r.code !== 0) failed.push({ name: `${id}:maven test`, detail: r.stderr || r.stdout || "command failed" });
    }
  }
  return failed;
}

function main() {
  const mode = process.argv[2] || "validate";
  if (["up", "validate", "state", "fetch", "watch"].includes(mode) === false) {
    console.error("Usage: node scripts/kovian-local.mjs [up|validate|state|fetch|watch]");
    process.exit(2);
  }

  const root = findRoot();
  if (!root) {
    console.error("KOVIAN workspace not found. Set KOVIAN_WORKSPACE_ROOT or place the four repositories under the same root.");
    process.exit(2);
  }

  const states = REPOS.map((item) => repoState(root, item));
  if (mode === "state") {
    console.log(JSON.stringify({ root, requiredBranch: REQUIRED_BRANCH, repositories: states }, null, 2));
    return;
  }
  if (mode === "fetch") {
    const fetched = fetchAll(root);
    console.log(JSON.stringify({ root, requiredBranch: REQUIRED_BRANCH, fetched }, null, 2));
    process.exit(fetched.some((x) => x.code !== 0 && !x.skipped) ? 1 : 0);
  }

  if (mode === "watch") {
    const intervalMs = Math.max(60000, Number(process.env.KOVIAN_FETCH_INTERVAL_MS || 60000));
    console.log(JSON.stringify({ event: "watch_started", root, intervalMs, requiredBranch: REQUIRED_BRANCH }));
    const tick = () => {
      const fetched = fetchAll(root);
      console.log(JSON.stringify({ event: "fetch", at: new Date().toISOString(), fetched }));
    };
    tick();
    setInterval(tick, intervalMs);
    return;
  }

  const failed = [];
  if (states.some((x) => x.branch !== REQUIRED_BRANCH)) {
    failed.push({ name: "branch-guard", detail: `One or more repositories are not on ${REQUIRED_BRANCH}. No branch mutation will be attempted.` });
  }

  if (mode === "up" || mode === "validate") {
    for (const item of REPOS) {
      if (item.id === "KOVIAN") continue;
      const result = compose(root, item.dir);
      if (!result.skipped && result.code !== 0) failed.push({ name: `${item.id}:docker-compose`, detail: result.detail });
    }
  }

  if (mode === "validate" && failed.length === 0) {
    failed.push(...validate(root, states));
  }

  const report = {
    schemaVersion: 1,
    generatedAt: new Date().toISOString(),
    mode,
    workspaceRoot: root,
    requiredBranch: REQUIRED_BRANCH,
    productionExecutionAllowed: false,
    repositories: states,
    failed
  };
  writeReport(root, report);
  console.log(JSON.stringify(report, null, 2));
  process.exit(failed.length ? 1 : 0);
}

main();
