import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";

const readRepoFile = (relativePath) =>
  readFile(new URL("../" + relativePath, import.meta.url), "utf8");

test("desktop backend and release publisher share the per-user updater storage root", async () => {
  const [rust, desktopConfig, publisher, localTauriConfig, buildScript, configGenerator] = await Promise.all([
    readRepoFile("src-tauri/src/main.rs"),
    readRepoFile("apps/api/src/main/resources/application-desktop.yml"),
    readRepoFile("scripts/publish-local-release.ps1"),
    readRepoFile("src-tauri/tauri.local-auto-update.json"),
    readRepoFile("scripts/build-windows-installer.ps1"),
    readRepoFile("scripts/configure-tauri-build.mjs"),
  ]);

  assert.match(rust, /\.env\("KOVIAN_DESKTOP_UPDATER_DIR",\s*&updater_storage_dir\)/);
  assert.match(rust, /resolve_data_dir\(\)\.join\("releases"\)/);
  assert.match(desktopConfig, /root:\s*\$\{KOVIAN_DESKTOP_UPDATER_DIR:artifacts\/releases\}/);
  assert.match(publisher, /Join-Path \$env:LOCALAPPDATA "KOVIAN\\releases"/);
  assert.match(publisher, /artifactUri = "\$cleanVersion\/tauri-updater"/);
  assert.ok(publisher.includes("UNSAFE_FORCE_DISABLED"));
  assert.ok(publisher.includes("RELEASE_ALREADY_EXISTS"));
  assert.ok(publisher.includes("STORAGE_RELEASE_ALREADY_EXISTS"));
  assert.ok(publisher.includes("FILES_STAGED_API_REGISTRATION_FAILED"));
  assert.match(localTauriConfig, /\{\{target\}\}\/\{\{current_version\}\}\/latest\.json\?channel=beta/);
  assert.equal(JSON.parse(localTauriConfig).plugins.updater.dangerousInsecureTransportProtocol, true);
  assert.equal(JSON.parse(localTauriConfig).bundle.windows.nsis.installMode, "currentUser");
  assert.equal(JSON.parse(localTauriConfig).bundle.windows.wix.upgradeCode, "69cd32d6-d5dd-51e2-9102-1573164f1978");
  assert.ok(buildScript.includes("{{target}}/{{current_version}}/latest.json?channel=$($Channel.ToLowerInvariant())"));
  assert.ok(!buildScript.includes("{{target}}-{{arch}}/{{current_version}}/latest.json"));
  assert.ok(configGenerator.includes('"channel=" + channel.toLowerCase()'));
  assert.ok(configGenerator.includes("Endpoint deve incluir {{target}}, {{current_version}} e o canal de release"));
});

test("native updater persists only schema-valid pending installation intents", async () => {
  const rust = await readRepoFile("src-tauri/src/main.rs");

  assert.match(rust, /fn validate_pending_update_payload\(payload_json: &str\) -> bool/);
  assert.match(rust, /schema_version == Some\(1\)/);
  assert.match(rust, /target\.is_some_and\(is_bounded_version\)/);
  assert.match(rust, /previous\.is_some_and\(is_bounded_version\)/);
  assert.match(rust, /attempt_id\.is_some_and\(is_bounded_identifier\)/);
  assert.match(rust, /idempotency_key\.is_some_and\(is_bounded_identifier\)/);
  assert.match(rust, /state == Some\("INSTALL_REQUESTED"\)/);
  assert.match(rust, /channel\s*\.map\(\|value\| value == "STABLE" \|\| value == "BETA"\)\s*\.unwrap_or\(true\)/);
  assert.match(rust, /fn desktop_updater_save_pending\(payload_json: String\) -> bool \{\s*if !validate_pending_update_payload\(&payload_json\)/);
  assert.match(rust, /fn desktop_updater_load_pending\(\) -> Option<String> \{\s*let path = resolve_updater_pending_path\(\);\s*let payload = fs::read_to_string\(path\)\.ok\(\)\?;\s*validate_pending_update_payload\(&payload\)\.then_some\(payload\)/);
  assert.match(rust, /pending_update_accepts_only_complete_bounded_install_intents/);
});