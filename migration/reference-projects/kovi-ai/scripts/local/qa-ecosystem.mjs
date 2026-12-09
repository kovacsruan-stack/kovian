import { mkdir, writeFile } from "node:fs/promises";
import { exec } from "node:child_process";
import { promisify } from "node:util";
import { join } from "node:path";

const runProcess = promisify(exec);
const root = process.cwd();
const frontends = [
  { name: "KOVI AI frontend", cwd: join(root, "frontend"), env: { KOVI_QA_BASE_URL: "http://127.0.0.1:5176/app/" } },
  { name: "KOVIAN Fitness frontend", cwd: join(root, "../kovian-fitness/frontend"), env: { KOVIAN_FITNESS_QA_BASE_URL: "http://127.0.0.1:5175/" } },
  { name: "KOVIAN Finance frontend", cwd: join(root, "../kovian-finance/frontend"), env: { KOVIAN_FINANCE_QA_BASE_URL: "http://127.0.0.1:5177/app/" } },
];
const startedAt = new Date().toISOString();
const results = [];
const stageTimeoutMs = 180000;

function commandFor(cwd, args) {
  const binary = join(cwd, "node_modules", ".bin", process.platform === "win32" ? "playwright.cmd" : "playwright");
  return [binary, ...args].join(" ");
}

async function run(name, cwd, args, extraEnv = {}) {
  const started = Date.now();
  const command = commandFor(cwd, args);
  console.log(`[RUN ] ${name} :: ${command}`);
  try {
    const result = await runProcess(command, {
      cwd,
      timeout: stageTimeoutMs,
      env: { ...process.env, ...extraEnv, CI: "1" },
      maxBuffer: 8 * 1024 * 1024,
      windowsHide: true,
      shell: process.platform === "win32",
    });
    const output = `${result.stdout}${result.stderr}`.slice(-12000);
    results.push({ name, ok: true, durationMs: Date.now() - started, output });
    console.log(`[PASS] ${name} (${Math.round((Date.now() - started) / 1000)}s)`);
  } catch (error) {
    const output = `${error?.stdout ?? ""}${error?.stderr ?? ""}`.slice(-12000);
    const message = error instanceof Error ? error.message : String(error);
    results.push({ name, ok: false, durationMs: Date.now() - started, output, error: message });
    console.error(`[FAIL] ${name} (${Math.round((Date.now() - started) / 1000)}s)`);
    console.error(output || message);
  }
}

for (const item of frontends) {
  await run(`${item.name} browser-install`, item.cwd, ["install", "chromium"], item.env);
}
for (const item of frontends) {
  await run(item.name, item.cwd, ["test", "--project=chromium"], item.env);
}

const finishedAt = new Date().toISOString();
const passed = results.filter((item) => item.ok).length;
const report = {
  schemaVersion: 10,
  startedAt,
  finishedAt,
  ok: results.every((item) => item.ok),
  summary: { total: results.length, passed, failed: results.length - passed },
  mode: "local-playwright",
  browser: "chromium",
  projects: ["chromium"],
  stageTimeoutMs,
  results,
};
const artifactDir = join(root, "artifacts/local-qa");
await mkdir(artifactDir, { recursive: true });
await writeFile(join(artifactDir, "latest.json"), JSON.stringify(report, null, 2));
console.log(`KOVIAN LOCAL QA: ${report.ok ? "PASSED" : "NOT READY"} — ${passed}/${results.length}`);
if (!report.ok) process.exitCode = 1;
