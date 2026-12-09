import { access, readFile } from "node:fs/promises";
import { join, resolve } from "node:path";

const root = process.cwd();
const repos = [
  { name: "KOVI AI", path: root, required: ["package.json", "package-lock.json", "docker-compose.local.yml"] },
  { name: "KOVIAN Fitness", path: resolve(root, process.env.KOVIAN_FITNESS_ROOT ?? "../kovian-fitness"), required: ["pom.xml", "mvnw", "docker-compose.local.yml", "frontend/package.json"] },
  { name: "KOVIAN Finance", path: resolve(root, process.env.KOVIAN_FINANCE_ROOT ?? "../kovian-finance"), required: ["pom.xml", "docker-compose.local.yml", "frontend/package.json"] },
];

const failures = [];
for (const repo of repos) {
  for (const relative of repo.required) {
    try {
      await access(join(repo.path, relative));
    } catch {
      failures.push(`${repo.name}: missing ${relative}`);
    }
  }
}

async function assertCleanEnvFiles(repo) {
  let tracked = "";
  try {
    const { execFile } = await import("node:child_process");
    const { promisify } = await import("node:util");
    const exec = promisify(execFile);
    tracked = (await exec("git", ["ls-files"], { cwd: repo.path })).stdout;
  } catch {
    return;
  }
  const bad = tracked.split("\n").map(x => x.trim()).filter(Boolean)
    .filter(x => /(^|\/)(\.env(?:\.[^/]+)?)$/.test(x) && !/(^|\/)\.env\.example$/.test(x));
  if (bad.length) failures.push(`${repo.name}: tracked environment files: ${bad.join(", ")}`);
}

for (const repo of repos) await assertCleanEnvFiles(repo);

const composeText = await readFile(join(root, "docker-compose.local.yml"), "utf8");
if (!composeText.includes("KOVIAN_FITNESS_BASE_URL: http://host.docker.internal:8081")) {
  failures.push("KOVI AI: local compose must point Fitness to the local-only host gateway.");
}
if (!composeText.includes("KOVIAN_FINANCE_BASE_URL: http://host.docker.internal:8082")) {
  failures.push("KOVI AI: local compose must point Finance to the local-only host gateway.");
}

const result = {
  ok: failures.length === 0,
  mode: "local-only",
  checked: repos.map(r => r.name),
  failures,
};
console.log(JSON.stringify(result, null, 2));
if (failures.length) process.exit(1);
