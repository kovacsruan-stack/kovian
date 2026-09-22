#!/usr/bin/env node
import fs from "node:fs";
import path from "node:path";
import { spawnSync } from "node:child_process";
import { fileURLToPath } from "node:url";

const REQUIRED_BRANCH = process.env.KOVIAN_REQUIRED_BRANCH || "feat/local-dev-orchestration";
const DEFAULT_ROOT = process.env.KOVIAN_WORKSPACE_ROOT || "D:\\GitHub";
const FETCH_INTERVAL_MS = Math.max(60000, Number(process.env.KOVIAN_FETCH_INTERVAL_MS || 60000));
const HEALTH_TIMEOUT_MS = Math.max(30000, Number(process.env.KOVIAN_HEALTH_TIMEOUT_MS || 120000));
const HEALTH_POLL_MS = Math.max(1000, Number(process.env.KOVIAN_HEALTH_POLL_MS || 5000));
const WATCH_TASK_NAME = "KOVIAN Local Fetch Watch";

const REPOS = [
  { id: "KOVIAN", dir: "kovian" },
  { id: "kovi-ai", dir: "kovi-ai" },
  { id: "kovian-fitness", dir: "kovian-fitness" },
  { id: "kovian-finance", dir: "kovian-finance" }
];

const here = path.dirname(fileURLToPath(import.meta.url));
const isWindows = process.platform === "win32";
const npmCommand = isWindows ? "npm.cmd" : "npm";
const mvnwCommand = isWindows ? "mvnw.cmd" : "./mvnw";

function run(command, args, cwd, options = {}) {
  const result = spawnSync(command, args, {
    cwd,
    encoding: "utf8",
    shell: false,
    windowsHide: true,
    timeout: options.timeout ?? 120000,
    stdio: options.capture === false ? "inherit" : ["ignore", "pipe", "pipe"]
  });
  const stdout = result.stdout?.trim() ?? "";
  const stderr = result.stderr?.trim() ?? "";
  const timedOut = Boolean(result.error?.code === "ETIMEDOUT");
  return {
    code: result.status ?? (timedOut ? 124 : 1),
    stdout,
    stderr,
    timedOut,
    error: result.error?.message ?? null,
    signal: result.signal ?? null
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
    if (REPOS.every((repo) => fs.existsSync(path.join(candidate, repo.dir, ".git")))) {
      return path.resolve(candidate);
    }
  }
  return null;
}

function fetchRepo(root, item) {
  const repo = path.join(root, item.dir);
  if (!fs.existsSync(path.join(repo, ".git"))) {
    return { id: item.id, skipped: true, ok: false, code: null, detail: "repository not found" };
  }
  const result = git(repo, ["fetch", "--prune", "origin", REQUIRED_BRANCH]);
  return {
    id: item.id,
    skipped: false,
    code: result.code,
    ok: result.code === 0,
    timedOut: result.timedOut,
    detail: result.stderr || result.stdout || "fetch completed"
  };
}

function fetchAll(root) {
  return REPOS.map((item) => fetchRepo(root, item));
}

function repoState(root, item) {
  const repo = path.join(root, item.dir);
  if (!fs.existsSync(repo)) {
    return { ...item, path: repo, exists: false, branch: null, sha: null, dirty: false, status: [] };
  }
  const branch = git(repo, ["branch", "--show-current"]);
  const status = git(repo, ["status", "--porcelain=v1"]);
  const sha = git(repo, ["rev-parse", "HEAD"]);
  return {
    ...item,
    path: repo,
    exists: true,
    branch: branch.stdout || null,
    sha: sha.stdout || null,
    dirty: Boolean(status.stdout),
    status: status.stdout ? status.stdout.split("\n").slice(0, 50) : []
  };
}

function composeFileFor(root, repoDir) {
  const repo = path.join(root, repoDir);
  const candidates = [
    path.join(repo, "docker-compose.local.yml"),
    path.join(repo, "docker", "docker-compose-local.yml")
  ];
  return candidates.find((candidate) => fs.existsSync(candidate)) ?? null;
}

function compose(root, repoDir) {
  const repo = path.join(root, repoDir);
  const composeFile = composeFileFor(root, repoDir);
  if (!composeFile) {
    return { skipped: true, code: null, composeFile: null, detail: "No supported local compose file found." };
  }
  const relativeComposeFile = path.relative(repo, composeFile);
  const result = run(
    "docker",
    ["compose", "--progress", "plain", "-f", relativeComposeFile, "up", "-d", "--build"],
    repo,
    { timeout: 900000 }
  );
  return {
    skipped: false,
    code: result.code,
    timedOut: result.timedOut,
    composeFile: relativeComposeFile,
    stdout: result.stdout,
    stderr: result.stderr,
    detail: result.stderr || result.stdout || "docker compose completed"
  };
}

function composeDiagnostics(root, repoDir, composeFile) {
  if (!composeFile) return null;
  const repo = path.join(root, repoDir);
  const ps = run("docker", ["compose", "-f", composeFile, "ps", "-a"], repo, { timeout: 60000 });
  const logs = run("docker", ["compose", "-f", composeFile, "logs", "--no-color", "--tail", "120"], repo, { timeout: 120000 });
  return {
    ps: ps.stdout || ps.stderr || "(no compose ps output)",
    logs: logs.stdout || logs.stderr || "(no compose logs output)"
  };
}

function powershell(command, cwd, timeout = 60000) {
  return run(
    "powershell.exe",
    ["-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-Command", command],
    cwd,
    { timeout }
  );
}

function healthCheck(url) {
  if (!isWindows) {
    const result = run("curl", ["-fsS", "--max-time", "8", url], process.cwd(), { timeout: 15000 });
    return { ok: result.code === 0, status: result.code === 0 ? 200 : null, body: result.stdout, error: result.stderr || null };
  }

  const escapedUrl = url.replaceAll("'", "''");
  const script = [
    "$ProgressPreference='SilentlyContinue';",
    "$ErrorActionPreference='Stop';",
    "try {",
    " $r=Invoke-WebRequest -UseBasicParsing -TimeoutSec 8 -Uri '" + escapedUrl + "';",
    " Write-Output ('STATUS=' + [int]$r.StatusCode);",
    " Write-Output ('BODY=' + ($r.Content -replace [Environment]::NewLine, ' '));",
    " exit 0;",
    "} catch {",
    " if ($_.Exception.Response) { Write-Output ('STATUS=' + [int]$_.Exception.Response.StatusCode.value__); }",
    " Write-Output ('ERROR=' + $_.Exception.Message);",
    " exit 1;",
    "}"
  ].join(" ");

  const result = powershell(script, process.cwd(), 15000);
  const statusMatch = result.stdout.match(/STATUS=(\d+)/);
  const bodyMatch = result.stdout.match(/BODY=(.*)/);
  const errorMatch = result.stdout.match(/ERROR=(.*)/);
  return {
    ok: result.code === 0 && Number(statusMatch?.[1] ?? 0) >= 200 && Number(statusMatch?.[1] ?? 0) < 300,
    status: statusMatch ? Number(statusMatch[1]) : null,
    body: bodyMatch?.[1] ?? "",
    error: errorMatch?.[1] ?? (result.stderr || null)
  };
}

function waitForHealth(checks) {
  const startedAt = Date.now();
  const attempts = [];
  while (Date.now() - startedAt <= HEALTH_TIMEOUT_MS) {
    let allHealthy = true;
    for (const check of checks) {
      const result = healthCheck(check.url);
      attempts.push({
        at: new Date().toISOString(),
        name: check.name,
        url: check.url,
        ok: result.ok,
        status: result.status,
        body: result.body,
        error: result.error
      });
      if (!result.ok) allHealthy = false;
    }
    if (allHealthy) return { ok: true, elapsedMs: Date.now() - startedAt, attempts };
    const remaining = HEALTH_TIMEOUT_MS - (Date.now() - startedAt);
    if (remaining <= 0) break;
    const waitMs = Math.min(HEALTH_POLL_MS, remaining);
    const sleepResult = powershell("Start-Sleep -Milliseconds " + waitMs, process.cwd(), waitMs + 5000);
    if (sleepResult.code !== 0) break;
  }
  return { ok: false, elapsedMs: Date.now() - startedAt, attempts };
}

function executeCheck(name, command, args, cwd, timeout, category) {
  const startedAt = Date.now();
  const result = run(command, args, cwd, { timeout });
  return {
    name,
    category,
    command: [command, ...args].join(" "),
    cwd,
    code: result.code,
    ok: result.code === 0,
    timedOut: result.timedOut,
    elapsedMs: Date.now() - startedAt,
    stdout: result.stdout,
    stderr: result.stderr,
    error: result.error
  };
}

function classifyCommandFailure(result) {
  if (result.timedOut) return "environment failure";
  if (/test|mvn.*test|npm run test/i.test(result.name)) return "test failure";
  if (/build/i.test(result.name)) return "build failure";
  if (/typecheck|lint/i.test(result.name)) return "build failure";
  return "environment failure";
}

function validate(root, states) {
  const failed = [];
  const checks = [];
  const diagnostics = [];

  for (const state of states) {
    if (!state.exists) {
      failed.push({ name: state.id + ":repository", category: "environment failure", detail: "Repository not found." });
      continue;
    }
    if (state.branch !== REQUIRED_BRANCH) {
      failed.push({
        name: state.id + ":branch",
        category: "safety failure",
        detail: "Expected " + REQUIRED_BRANCH + ", found " + (state.branch ?? "unknown") + ". No branch mutation will be attempted."
      });
    }
  }

  const healthChecks = [
    ["KOVI AI health", "http://localhost:3003/health", "kovi-ai"],
    ["KOVIAN Fitness health", "http://localhost:8081/actuator/health", "kovian-fitness"],
    ["KOVIAN Finance health", "http://localhost:8082/actuator/health", "kovian-finance"]
  ];

  const health = waitForHealth(healthChecks.map(([name, url]) => ({ name, url })));
  checks.push({
    name: "service health",
    category: health.ok ? "health" : "health timeout",
    ok: health.ok,
    elapsedMs: health.elapsedMs,
    attempts: health.attempts
  });

  if (!health.ok) {
    for (const [name, url, repoDir] of healthChecks) {
      const latest = [...health.attempts].reverse().find((attempt) => attempt.name === name);
      failed.push({
        name,
        category: "health timeout",
        detail:
          "Health endpoint unavailable after " +
          Math.round(health.elapsedMs / 1000) +
          "s: " +
          url +
          "; last status=" +
          (latest?.status ?? "none") +
          "; last error=" +
          (latest?.error ?? "none")
      });
      const composeFile = composeFileFor(root, repoDir);
      if (composeFile) {
        diagnostics.push({
          repository: repoDir,
          composeFile: path.relative(path.join(root, repoDir), composeFile),
          ...composeDiagnostics(root, repoDir, path.relative(path.join(root, repoDir), composeFile))
        });
      }
    }
  }

  const kovi = path.join(root, "kovi-ai");
  if (fs.existsSync(path.join(kovi, "package.json"))) {
    const nodeChecks = [
      ["KOVI AI: npm run typecheck", ["run", "typecheck"], 900000],
      ["KOVI AI: npm run lint", ["run", "lint"], 900000],
      ["KOVI AI: npm run test", ["run", "test"], 900000],
      ["KOVI AI: npm run build", ["run", "build"], 900000]
    ];
    for (const [name, args, timeout] of nodeChecks) {
      const result = executeCheck(name, npmCommand, args, kovi, timeout, "command");
      checks.push(result);
      if (!result.ok) {
        failed.push({
          name,
          category: classifyCommandFailure(result),
          detail: [
            "exit=" + result.code,
            result.timedOut ? "timeout=true" : null,
            result.stderr ? "stderr:\n" + result.stderr : null,
            result.stdout ? "stdout:\n" + result.stdout : null,
            result.error ? "error=" + result.error : null
          ].filter(Boolean).join("\n")
        });
      }
    }
  } else {
    failed.push({ name: "KOVI AI:package.json", category: "environment failure", detail: "package.json not found." });
  }

  for (const id of ["kovian-fitness", "kovian-finance"]) {
    const repo = path.join(root, id);
    if (!fs.existsSync(path.join(repo, "pom.xml"))) {
      failed.push({ name: id + ":pom.xml", category: "environment failure", detail: "pom.xml not found." });
      continue;
    }
    const result = executeCheck(id + ":mvnw -B test", mvnwCommand, ["-B", "test"], repo, 1200000, "command");
    checks.push(result);
    if (!result.ok) {
      failed.push({
        name: result.name,
        category: "test failure",
        detail: [
          "exit=" + result.code,
          result.timedOut ? "timeout=true" : null,
          result.stderr ? "stderr:\n" + result.stderr : null,
          result.stdout ? "stdout:\n" + result.stdout : null,
          result.error ? "error=" + result.error : null
        ].filter(Boolean).join("\n")
      });
    }
  }

  return { failed, checks, diagnostics };
}

function writeReport(root, report) {
  const dir = path.join(root, "kovian", "artifacts", "local-validation");
  fs.mkdirSync(dir, { recursive: true });
  const stamp = new Date().toISOString().replaceAll(":", "-");
  fs.writeFileSync(path.join(dir, "latest.json"), JSON.stringify(report, null, 2));
  fs.writeFileSync(path.join(dir, "run-" + stamp + ".json"), JSON.stringify(report, null, 2));

  if (!report.failed.length) return;

  const lines = [
    "# KOVIAN Local Validation Error Report",
    "",
    "Generated: " + report.generatedAt,
    "Workspace: " + root,
    "Required branch: " + REQUIRED_BRANCH,
    "Mode: " + report.mode,
    "",
    "## Failed checks",
    "",
    ...report.failed.map((x) => "- **[" + x.category + "] " + x.name + "**: " + x.detail),
    "",
    "## Command evidence",
    "",
    ...(report.checks ?? []).map((x) =>
      [
        "### " + x.name,
        "- Category: " + (x.category ?? "health"),
        "- OK: " + x.ok,
        x.command ? "- Command: " + x.command : null,
        x.cwd ? "- CWD: " + x.cwd : null,
        "- Elapsed: " + (x.elapsedMs ?? 0) + "ms",
        x.stdout ? "- stdout:\n~~~text\n" + x.stdout + "\n~~~" : null,
        x.stderr ? "- stderr:\n~~~text\n" + x.stderr + "\n~~~" : null
      ].filter(Boolean).join("\n")
    ),
    "",
    "## Repository state",
    "",
    ...report.repositories.map((r) => "- " + r.id + ": branch=" + (r.branch ?? "unknown") + ", sha=" + (r.sha ?? "unknown") + ", dirty=" + r.dirty),
    "",
    "## Infrastructure diagnostics",
    "",
    ...(report.diagnostics ?? []).map((x) =>
      [
        "### " + x.repository,
        "Compose: " + x.composeFile,
        "",
        "#### docker compose ps",
        "~~~text",
        x.ps,
        "~~~",
        "",
        "#### docker compose logs",
        "~~~text",
        x.logs,
        "~~~"
      ].join("\n")
    ),
    "",
    "## Safety",
    "",
    "This report never authorizes production mutation, branch changes, merges, rebases, resets, stashes, cleans, or deployment."
  ];
  fs.writeFileSync(path.join(dir, "ERROR_REPORT.md"), lines.join("\n"));
}

function installWatchTask(root) {
  if (!isWindows) return { ok: false, detail: "Persistent Task Scheduler installation is only supported on Windows." };

  const scriptPath = path.join(root, "kovian", "scripts", "kovian-local.mjs");
  const nodePath = process.execPath;
  const escapedScript = scriptPath.replaceAll("'", "''").replaceAll("\\", "/");
  const escapedNode = nodePath.replaceAll("'", "''");
  const workingDirectory = path.dirname(scriptPath).replaceAll("'", "''");

  const command = [
    "$ErrorActionPreference='Stop';",
    "$action=New-ScheduledTaskAction -Execute '" + escapedNode + "' -Argument '\"" + escapedScript + "\" watch' -WorkingDirectory '" + workingDirectory + "';",
    "$trigger=New-ScheduledTaskTrigger -AtLogOn;",
    "$settings=New-ScheduledTaskSettingsSet -StartWhenAvailable -RestartCount 999 -RestartInterval (New-TimeSpan -Minutes 1) -ExecutionTimeLimit ([TimeSpan]::Zero);",
    "Register-ScheduledTask -TaskName '" + WATCH_TASK_NAME + "' -Action $action -Trigger $trigger -Settings $settings -Description 'KOVIAN automatic safe git fetch watcher. No pull, merge, checkout, reset, rebase, stash or clean.' -Force | Out-Null;",
    "Start-ScheduledTask -TaskName '" + WATCH_TASK_NAME + "';"
  ].join(" ");

  const result = powershell(command, root, 60000);
  return { ok: result.code === 0, code: result.code, detail: result.stderr || result.stdout || "Task Scheduler task installed." };
}

function watchTaskStatus(root) {
  if (!isWindows) return { ok: false, detail: "Windows Task Scheduler is unavailable." };
  const result = powershell(
    "try { Get-ScheduledTask -TaskName '" + WATCH_TASK_NAME + "' | Select-Object TaskName,State,TaskPath | ConvertTo-Json -Compress } catch { exit 1 }",
    root,
    30000
  );
  return { ok: result.code === 0, detail: result.stdout || result.stderr || "Task not found." };
}

function removeWatchTask(root) {
  if (!isWindows) return { ok: false, detail: "Windows Task Scheduler is unavailable." };
  const result = powershell(
    "try { Unregister-ScheduledTask -TaskName '" + WATCH_TASK_NAME + "' -Confirm:$false; Write-Output 'removed' } catch { if ($_.Exception.Message -match 'cannot find|not find') { Write-Output 'not installed' } else { throw } }",
    root,
    30000
  );
  return { ok: result.code === 0, detail: result.stdout || result.stderr || "Task removal completed." };
}

function main() {
  const mode = process.argv[2] || "validate";
  const validModes = ["up", "validate", "state", "fetch", "watch", "watch-install", "watch-status", "watch-remove"];

  if (!validModes.includes(mode)) {
    console.error("Usage: node scripts/kovian-local.mjs [" + validModes.join("|") + "]");
    process.exit(2);
  }

  const root = findRoot();
  if (!root) {
    console.error("KOVIAN workspace not found. Set KOVIAN_WORKSPACE_ROOT or place the four repositories under the same root.");
    process.exit(2);
  }

  if (mode === "watch-install") {
    const result = installWatchTask(root);
    console.log(JSON.stringify({ event: "watch_install", root, taskName: WATCH_TASK_NAME, intervalMs: FETCH_INTERVAL_MS, result }, null, 2));
    process.exit(result.ok ? 0 : 1);
  }

  if (mode === "watch-status") {
    console.log(JSON.stringify({ event: "watch_status", root, taskName: WATCH_TASK_NAME, result: watchTaskStatus(root) }, null, 2));
    return;
  }

  if (mode === "watch-remove") {
    const result = removeWatchTask(root);
    console.log(JSON.stringify({ event: "watch_remove", root, taskName: WATCH_TASK_NAME, result }, null, 2));
    process.exit(result.ok ? 0 : 1);
  }

  const states = REPOS.map((item) => repoState(root, item));

  if (mode === "state") {
    console.log(JSON.stringify({ schemaVersion: 1, root, requiredBranch: REQUIRED_BRANCH, repositories: states }, null, 2));
    return;
  }

  if (mode === "fetch") {
    const fetched = fetchAll(root);
    console.log(JSON.stringify({ schemaVersion: 1, root, requiredBranch: REQUIRED_BRANCH, fetched }, null, 2));
    process.exit(fetched.some((x) => x.code !== 0 && !x.skipped) ? 1 : 0);
  }

  if (mode === "watch") {
    console.log(JSON.stringify({
      event: "watch_started",
      root,
      intervalMs: FETCH_INTERVAL_MS,
      requiredBranch: REQUIRED_BRANCH,
      safety: {
        allowed: ["git fetch --prune origin <required-branch>"],
        forbidden: ["pull", "merge", "checkout", "reset", "rebase", "stash", "clean"]
      }
    }));
    const tick = () => {
      const fetched = fetchAll(root);
      console.log(JSON.stringify({ event: "fetch", at: new Date().toISOString(), fetched }));
    };
    tick();
    setInterval(tick, FETCH_INTERVAL_MS);
    return;
  }

  const failed = [];
  let checks = [];
  let diagnostics = [];

  if (states.some((state) => state.branch !== REQUIRED_BRANCH)) {
    failed.push({
      name: "branch-guard",
      category: "safety failure",
      detail: "One or more repositories are not on " + REQUIRED_BRANCH + ". No branch mutation will be attempted."
    });
  }

  if (mode === "up" || mode === "validate") {
    for (const item of REPOS) {
      if (item.id === "KOVIAN") continue;
      const result = compose(root, item.dir);
      if (!result.skipped && result.code !== 0) {
        const composeDiag = composeDiagnostics(root, item.dir, result.composeFile);
        failed.push({
          name: item.id + ":docker-compose",
          category: "infrastructure failure",
          detail: [
            "exit=" + result.code,
            result.timedOut ? "timeout=true" : null,
            result.detail,
            composeDiag ? "\ndocker compose ps:\n" + composeDiag.ps + "\n\ndocker compose logs:\n" + composeDiag.logs : null
          ].filter(Boolean).join("\n")
        });
      }
    }
  }

  if (mode === "validate" && failed.length === 0) {
    const validation = validate(root, states);
    failed.push(...validation.failed);
    checks = validation.checks;
    diagnostics = validation.diagnostics;
  }

  const report = {
    schemaVersion: 2,
    generatedAt: new Date().toISOString(),
    mode,
    workspaceRoot: root,
    requiredBranch: REQUIRED_BRANCH,
    productionExecutionAllowed: false,
    repositories: states,
    checks,
    diagnostics,
    failed
  };

  writeReport(root, report);
  console.log(JSON.stringify(report, null, 2));
  process.exit(failed.length ? 1 : 0);
}

main();
