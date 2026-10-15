import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import { setTimeout as delay } from "node:timers/promises";
import { createRequire } from "node:module";
import { fileURLToPath } from "node:url";
import path from "node:path";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const web = path.join(root, "apps", "web");
const require = createRequire(path.join(web, "package.json"));
const { chromium } = require("playwright");
const port = Number(process.env.KOVIAN_BROWSER_TEST_PORT ?? 4179);
const baseUrl = `http://127.0.0.1:${port}`;
const vite = spawn(process.execPath, [path.join(web, "node_modules", "vite", "bin", "vite.js"),
  "preview", "--host", "127.0.0.1", "--port", String(port), "--strictPort"], {
  cwd: web, stdio: "ignore", windowsHide: true,
});
let browser;

async function waitForPreview() {
  const deadline = Date.now() + 20_000;
  let lastError;
  while (Date.now() < deadline) {
    if (vite.exitCode !== null) throw new Error(`Vite preview exited early with code ${vite.exitCode}`);
    try {
      const response = await fetch(baseUrl);
      if (response.ok) return;
    } catch (error) { lastError = error; }
    await delay(250);
  }
  throw new Error(`Vite preview did not become ready: ${String(lastError ?? "timeout")}`);
}

try {
  await waitForPreview();
  const launchOptions = { headless: true, args: process.platform === "linux" ? ["--no-sandbox"] : [] };
  if (process.env.KOVIAN_CHROMIUM_EXECUTABLE_PATH) launchOptions.executablePath = process.env.KOVIAN_CHROMIUM_EXECUTABLE_PATH;
  browser = await chromium.launch(launchOptions);
  const page = await browser.newPage();
  const pageErrors = [];
  page.on("pageerror", error => pageErrors.push(error.message));
  const response = await page.goto(`${baseUrl}/book/e2e-smoke`, { waitUntil: "networkidle", timeout: 20_000 });
  assert.equal(response?.status(), 200, "SPA route should resolve through production preview");
  await page.getByRole("heading", { name: "Agende seu atendimento" }).waitFor();
  await page.getByText("O endereço da API ainda não foi configurado para o agendamento público.").waitFor();
  const desktopOverflow = await page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth);
  assert.equal(desktopOverflow, false, "Public booking page should not overflow horizontally on desktop");
  await page.setViewportSize({ width: 390, height: 844 });
  await page.getByRole("heading", { name: "Agende seu atendimento" }).waitFor();
  const mobileOverflow = await page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth);
  assert.equal(mobileOverflow, false, "Public booking page should not overflow horizontally on mobile");
  assert.deepEqual(pageErrors, [], `Unexpected browser runtime errors: ${pageErrors.join("; ")}`);
  console.log("Browser smoke passed: public booking route, fail-closed API configuration, desktop/mobile horizontal overflow and runtime-error checks.");
} finally {
  if (browser) await browser.close();
  if (vite.exitCode === null) vite.kill("SIGTERM");
  await Promise.race([new Promise(resolve => vite.once("exit", resolve)), delay(3_000)]);
}
