import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";

const readJson = async (path) => JSON.parse(await readFile(new URL(path, import.meta.url), "utf8"));

test("KOVIAN manifest defines the private Windows desktop edition", async () => {
  const manifest = await readJson("../products/kovian/manifest.json");
  assert.equal(manifest.edition, "private-windows-desktop");
  assert.equal(manifest.whiteLabel, false);
  assert.equal(manifest.salesModel, "none");
  assert.equal(manifest.architecture.saas, false);
  assert.equal(manifest.architecture.multiTenant, false);
  assert.equal(manifest.architecture.browserClient, false);
  assert.equal(manifest.architecture.desktopShell, "tauri-v2");
  assert.equal(manifest.architecture.aiMode, "hybrid-local-and-remote-providers");
  assert.equal(manifest.architecture.backup.clientSideEncryptionRequired, true);
  assert.equal(manifest.architecture.userModel, "single-owner");
  assert.equal(manifest.modules.includes("white-label"), false);
  assert.equal(manifest.modules.includes("team"), false);
  assert.equal(manifest.capabilities.includes("tenant-branding"), false);
});

test("desktop development servers bind only to loopback", async () => {
  const pkg = await readJson("../package.json");
  assert.match(pkg.scripts.dev, /--host 127\.0\.0\.1/);
  assert.match(pkg.scripts.preview, /--host 127\.0\.0\.1/);
});

test("desktop API profile binds to loopback and disables external operational integrations", async () => {
  const profile = await readFile(new URL("../apps/api/src/main/resources/application-desktop.yml", import.meta.url), "utf8");
  assert.match(profile, /address:\\s*127\\.0\\.0\\.1/);
  assert.match(profile, /allow-live-checkout:\\s*false/);
  assert.match(profile, /trust-proxy-headers:\\s*false/);
  assert.match(profile, /enabled:\\s*false/);
});

test("Tauri bundle targets Windows installers and does not enable an unprovisioned updater", async () => {
  const config = await readJson("../src-tauri/tauri.conf.json");
  assert.equal(config.productName, "KOVIAN");
  assert.deepEqual(config.bundle.targets, ["msi", "nsis"]);
  assert.equal(config.build.frontendDist, "../dist");
  assert.equal(config.app.windows.length, 1);
  assert.equal(config.plugins?.updater?.active, undefined);
});

test("Windows desktop workflow validates the app before bundling", async () => {
  const workflow = await readFile(new URL("../.github/workflows/windows-desktop-build.yml", import.meta.url), "utf8");
  assert.match(workflow, /npm run check/);
  assert.match(workflow, /tauri build/);
  assert.match(workflow, /windows-latest/);
});
