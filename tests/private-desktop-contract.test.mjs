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
  assert.match(profile, /address:\s*127\.0\.0\.1/);
  assert.match(profile, /allow-live-checkout:\s*false/);
  assert.match(profile, /trust-proxy-headers:\s*false/);
  assert.match(profile, /enabled:\s*false/);
  assert.match(profile, /KOVIAN_DESKTOP_SESSION_TOKEN/);
});

test("private desktop PostgreSQL container and managed API enforce fail-closed credentials without hardcoded plaintext defaults", async () => {
  const compose = await readFile(new URL("../desktop/docker-compose.desktop-postgres.yml", import.meta.url), "utf8");
  const profile = await readFile(new URL("../apps/api/src/main/resources/application-desktop.yml", import.meta.url), "utf8");

  // In accordance with SEC-01 and Prompt 30, static fallback passwords are eliminated from source files
  assert.match(compose, /POSTGRES_PASSWORD:\s*\$\{KOVIAN_DATABASE_PASSWORD/);
  assert.match(profile, /password:\s*\$\{KOVIAN_DATABASE_PASSWORD:\}/);
  assert.doesNotMatch(profile, /EF4D743F71D6FF4BE4C15A6454B953969B2ABF32830DF6A5B3E45ADDF64976C9/, "Static dev password hash must not be present in desktop profile");
  assert.doesNotMatch(compose, /EF4D743F71D6FF4BE4C15A6454B953969B2ABF32830DF6A5B3E45ADDF64976C9/, "Static dev password hash must not be present in compose file");
});

test("Tauri bundle targets Windows installers and does not enable an unprovisioned updater", async () => {
  const config = await readJson("../src-tauri/tauri.conf.json");
  assert.equal(config.productName, "KOVIAN");
  assert.deepEqual(config.bundle.targets, ["msi", "nsis"]);
  assert.equal(config.build.frontendDist, "../dist");
  assert.equal(config.build.devUrl, "http://127.0.0.1:3000");
  assert.match(config.app.security.csp, /connect-src[^;]*http:\/\/127\.0\.0\.1:\*/);
  assert.doesNotMatch(config.app.security.csp, /connect-src[^;]*http:\/\/localhost/);
  assert.equal(config.app.windows.length, 1);
  assert.equal(config.plugins?.updater?.active, undefined);
});

test("Windows desktop workflow validates the app before bundling", async () => {
  const workflow = await readFile(new URL("../.github/workflows/windows-desktop-build.yml", import.meta.url), "utf8");
  assert.match(workflow, /npm run check/);
  assert.match(workflow, /cargo fmt --manifest-path src-tauri\/Cargo\.toml -- --check/);
  assert.match(workflow, /cargo test --release --locked --manifest-path src-tauri\/Cargo\.toml/);
  assert.match(workflow, /mvnw\.cmd -B -ntp clean verify/);
  assert.doesNotMatch(workflow, /mvnw\.cmd package -DskipTests/);
  assert.match(workflow, /@tauri-apps\/cli@\^2 build/);
  assert.match(workflow, /windows-latest/);
});

test("Windows installer artifacts are persisted outside Vite dist and package all private runtime resources", async () => {
  const buildScript = await readFile(new URL("../scripts/build-windows-installer.ps1", import.meta.url), "utf8");
  const verifyScript = await readFile(new URL("../scripts/verify-windows-installer.ps1", import.meta.url), "utf8");
  const tauriConfig = await readJson("../src-tauri/tauri.private-first-install.json");
  const tauriMain = await readFile(new URL("../src-tauri/src/main.rs", import.meta.url), "utf8");

  assert.match(buildScript, /artifacts\\installers/);
  assert.doesNotMatch(buildScript, /dist\\installer/);
  assert.match(buildScript, /Split-Path -Parent \$PSScriptRoot/);
  assert.match(buildScript, /jlink\.exe/);
  assert.match(buildScript, /java\.net\.http/);
  assert.match(buildScript, /cargo check --locked/);
  assert.match(buildScript, /buildStartedAt/);
  assert.match(buildScript, /refusing to publish a stale artifact/);
  assert.doesNotMatch(buildScript, /D:\\GitHub\\kovian|C:\\Users\\Ruan/);
  assert.ok(tauriConfig.bundle.resources.some((resource) => resource.includes("artifacts/private-install/kovian-api-0.1.0-SNAPSHOT.jar")));
  assert.ok(tauriConfig.bundle.resources.some((resource) => resource.includes("java-runtime")));
  const configureTauri = await readFile(new URL("../scripts/configure-tauri-build.mjs", import.meta.url), "utf8");
  assert.match(configureTauri, /\.\.\/artifacts\/private-install\/kovian-api-0\.1\.0-SNAPSHOT\.jar/);
  assert.ok(tauriConfig.bundle.resources.some((resource) => resource.includes("start-desktop-postgres.ps1")));
  assert.ok(tauriConfig.bundle.resources.some((resource) => resource.includes("docker-compose.desktop-postgres.yml")));
  assert.match(tauriMain, /_up_/);
  assert.match(tauriMain, /kovian-api-0\.1\.0-SNAPSHOT\.jar/);
  assert.match(tauriMain, /java-runtime/);
  assert.match(tauriMain, /Never reuse an arbitrary listener/);
  assert.match(tauriMain, /fn generated_session_tokens_have_256_bits_and_are_unique/);
  assert.match(tauriMain, /fn durable_outbox_accepts_only_bounded_v2_envelopes/);
  assert.match(tauriMain, /fn atomic_write_replaces_existing_file/);
  assert.match(verifyScript, /msiexec/);
  assert.match(verifyScript, /sourceJarHash/);
  assert.match(verifyScript, /version.*21/);
  assert.match(verifyScript, /expectedMigrationCount/);
  assert.match(verifyScript, /tablesWithoutPolicies/);
  assert.match(verifyScript, /docker run/);
  assert.match(verifyScript, /flyway_schema_history/);
  assert.match(verifyScript, /FORCE RLS/);
  assert.match(verifyScript, /false\|false\|false\|false\|true/);
  assert.match(verifyScript, /false\|false\|false\|false\|false/);
  assert.match(verifyScript, /kovian_release_manager/);
  assert.match(verifyScript, /X-Kovian-Desktop-Nonce/);
  assert.match(verifyScript, /WINDOWS_INSTALLER_END_TO_END=SUCCESS/);
});

test("desktop local authentication enforces loopback socket, constant-time token digest, origin verification, and replay nonces", async () => {
  const authService = await readFile(new URL("../apps/api/src/main/java/com/kovian/api/desktop/DesktopLocalAuthService.java", import.meta.url), "utf8");
  const authFilter = await readFile(new URL("../apps/api/src/main/java/com/kovian/api/desktop/DesktopLocalAuthenticationFilter.java", import.meta.url), "utf8");
  const bridge = await readFile(new URL("../src/lib/desktopBridge.ts", import.meta.url), "utf8");
  const tauriMain = await readFile(new URL("../src-tauri/src/main.rs", import.meta.url), "utf8");

  assert.match(authService, /HEADER_DESKTOP_TOKEN = "X-Kovian-Desktop-Token"/);
  assert.match(authService, /HEADER_DESKTOP_CLIENT = "X-Kovian-Desktop-Client"/);
  assert.match(authService, /HEADER_DESKTOP_NONCE = "X-Kovian-Desktop-Nonce"/);
  assert.match(authService, /MessageDigest\.isEqual\(expectedTokenDigest, providedDigest\)/);
  assert.match(authService, /enforceLoopbackRemoteAddress/);
  assert.match(authService, /Replayed desktop request nonce rejected/);
  assert.match(authFilter, /DESKTOP_AUTH_REJECTED/);
  assert.match(bridge, /desktop_bootstrap_session/);
  assert.doesNotMatch(bridge, /localStorage\.(getItem|setItem)/);
  assert.match(tauriMain, /terminate_managed_backend/);
  assert.match(tauriMain, /KOVIAN_DESKTOP_SESSION_TOKEN/);
  assert.match(tauriMain, /RtlGenRandom|RNGCryptoServiceProvider/);
  assert.match(tauriMain, /CSPRNG entropy source is unavailable/);
  assert.doesNotMatch(tauriMain, /nanos.*pid/);
});

test("Windows credential vault encrypts secrets with AES-256-GCM, fails closed on DPAPI corruption, and never returns raw secret values", async () => {
  const vault = await readFile(new URL("../apps/api/src/main/java/com/kovian/api/desktop/WindowsDpapiCredentialVault.java", import.meta.url), "utf8");
  const controller = await readFile(new URL("../apps/api/src/main/java/com/kovian/api/desktop/DesktopRuntimeController.java", import.meta.url), "utf8");

  assert.match(vault, /AES\/GCM\/NoPadding/);
  assert.match(vault, /ENC:AES256GCM:/);
  assert.match(vault, /DPAPI:CURRENT_USER:/);
  assert.match(vault, /ProtectedData/);
  assert.match(vault, /WINDOWS_DPAPI_AES256_GCM/);
  assert.match(vault, /MFIT_ACCESS_TOKEN/);
  assert.match(vault, /AI_ONLINE_API_KEY/);
  assert.match(vault, /BACKUP_ENCRYPTION_KEY/);
  assert.match(vault, /failed to unprotect master\.key\.dpapi; refusing insecure fallback/);
  assert.match(vault, /\[Console\]::In\.ReadLine\(\)/);
  assert.match(vault, /master\.key\.dpapi\.tmp/);
  assert.match(controller, /@RequestMapping\("\/api\/desktop\/runtime"\)/);
  assert.doesNotMatch(controller, /resolveSecret/);
});

test("Private Hybrid V2 supports independent 24/7 cloud profile and durable outbox synchronization with sequence ordering, dead-lettering, and per-receipt reconciliation", async () => {
  const cloudProfile = await readFile(new URL("../apps/api/src/main/resources/application-cloud.yml", import.meta.url), "utf8");
  const bridge = await readFile(new URL("../src/lib/desktopBridge.ts", import.meta.url), "utf8");
  const tauriMain = await readFile(new URL("../src-tauri/src/main.rs", import.meta.url), "utf8");

  assert.match(cloudProfile, /edition:\s*private-hybrid-v2/);
  assert.match(cloudProfile, /allow-live-checkout:\s*false/);
  assert.match(bridge, /enqueueHybridOutboxCommand/);
  assert.match(bridge, /computeExponentialBackoffMs/);
  assert.match(bridge, /MAX_HYBRID_OUTBOX_RETRIES = 5/);
  assert.match(bridge, /recordHybridOutboxFailure/);
  assert.match(bridge, /reconcileHybridOutboxReceipts/);
  assert.match(bridge, /requeueDeadLetterHybridOutboxCommand/);
  assert.match(bridge, /hydrateHybridOutboxFromDisk/);
  assert.match(bridge, /DEAD_LETTER/);
  assert.match(bridge, /enqueueHybridOutboxCommandDurable/);
  assert.match(bridge, /DurableOutboxEnvelopeV2/);
  assert.match(bridge, /computeOutboxChecksum/);
  assert.match(bridge, /MAX_OUTBOX_STORAGE_COMMANDS = 1000/);
  assert.match(bridge, /MAX_OUTBOX_PAYLOAD_BYTES = 2 \* 1024 \* 1024/);
  assert.match(bridge, /OUTBOX_PERSISTENCE_FAILED/);
  assert.match(bridge, /OUTBOX_QUOTA_EXCEEDED/);
  assert.match(bridge, /getHybridOutboxMetrics/);
  assert.match(tauriMain, /KOVIAN_HYBRID_REMOTE_API_URL/);
  assert.match(tauriMain, /desktop_load_durable_outbox/);
  assert.match(tauriMain, /desktop_save_durable_outbox/);
  assert.match(tauriMain, /hybrid-outbox\.v1\.json/);
  assert.match(tauriMain, /validate_durable_outbox_payload/);
  assert.match(tauriMain, /atomic_write_file\(&final_path, payload_json\.as_bytes\(\)\)/);
  assert.match(tauriMain, /remove_file\(&final_path\)/);
});

test("KOVIAN Auto Update enforces Ed25519 signatures, SHA-256 integrity, anti-downgrade, cross-layer compatibility, and active-session protection", async () => {
  const autoUpdateService = await readFile(new URL("../apps/api/src/main/java/com/kovian/api/desktop/KovianAutoUpdateService.java", import.meta.url), "utf8");
  const runtimeController = await readFile(new URL("../apps/api/src/main/java/com/kovian/api/desktop/DesktopRuntimeController.java", import.meta.url), "utf8");
  const tauriMain = await readFile(new URL("../src-tauri/src/main.rs", import.meta.url), "utf8");
  const panel = await readFile(new URL("../src/components/TrainerModulePanel.tsx", import.meta.url), "utf8");
  const workflow = await readFile(new URL("../.github/workflows/windows-desktop-build.yml", import.meta.url), "utf8");

  assert.match(autoUpdateService, /DOWNGRADE_BLOCKED/);
  assert.match(autoUpdateService, /INCOMPATIBLE_VERSION/);
  assert.match(autoUpdateService, /ARTIFACT_TAMPERED/);
  assert.match(autoUpdateService, /SIGNATURE_INVALID/);
  assert.match(autoUpdateService, /SIGNING_KEY_UNCONFIGURED/);
  assert.match(autoUpdateService, /RESTART_BLOCKED_ACTIVE_SESSION/);
  assert.match(autoUpdateService, /INSTALL_FAILED_ROLLED_BACK/);
  assert.match(autoUpdateService, /Ed25519/);
  assert.match(runtimeController, /@GetMapping\("\/auto-update\/status"\)/);
  assert.match(runtimeController, /@PostMapping\("\/auto-update\/check"\)/);
  assert.match(runtimeController, /@PostMapping\("\/auto-update\/decision"\)/);
  assert.match(tauriMain, /desktop_updater_status/);
  assert.match(panel, /KOVIAN Auto Update/);
  assert.match(panel, /Atualizar agora/);
  assert.match(panel, /Atualizar depois/);
  assert.match(workflow, /TAURI_SIGNING_PRIVATE_KEY/);
  assert.match(workflow, /kovian-release-checksums\.json/);
});

test("desktop bridge implements document path sanitization, upload validation, voice command classification, and plugin manifest validation", async () => {
  const bridge = await readFile(new URL("../src/lib/desktopBridge.ts", import.meta.url), "utf8");

  // Document Sanitization & Validation (Bloco 21)
  assert.match(bridge, /function sanitizeDocumentPath/);
  assert.match(bridge, /MAX_DOCUMENT_FILE_SIZE_BYTES = 15 \* 1024 \* 1024/);
  assert.match(bridge, /ALLOWED_DOCUMENT_EXTENSIONS/);
  assert.match(bridge, /function validateDocumentUpload/);

  // Voice Command Classification & Sensitivity (Bloco 22)
  assert.match(bridge, /type VoiceCommandIntent/);
  assert.match(bridge, /function classifyVoiceCommand/);
  assert.match(bridge, /CONSULT_AGENDA/);
  assert.match(bridge, /CONSULT_FINANCE/);
  assert.match(bridge, /CALL_TRAINER_RUAN/);

  // Plugin Manifest Validation (Bloco 18)
  assert.match(bridge, /interface KovianPluginManifest/);
  assert.match(bridge, /type KovianPluginPermission/);
  assert.match(bridge, /function validatePluginManifest/);
  assert.match(bridge, /compareSemverStrings/);
});

test("durable outbox enforces asynchronous write confirmation, write serialization, checksum integrity, and storage quotas", async () => {
  const bridge = await readFile(new URL("../src/lib/desktopBridge.ts", import.meta.url), "utf8");

  // Serialization & Concurrency Protection
  assert.match(bridge, /function serializeDiskWrite/);
  assert.match(bridge, /let writeLockChain: Promise<boolean>/);

  // Storage Quota & Retention Protection
  assert.match(bridge, /MAX_OUTBOX_STORAGE_COMMANDS = 1000/);
  assert.match(bridge, /MAX_OUTBOX_PAYLOAD_BYTES = 2 \* 1024 \* 1024/);
  assert.match(bridge, /MAX_OUTBOX_DEAD_LETTERS_RETENTION = 100/);
  assert.match(bridge, /OUTBOX_QUOTA_EXCEEDED/);

  // Durable Async Enqueue with disk confirmation
  assert.match(bridge, /async function enqueueHybridOutboxCommandDurable/);
  assert.match(bridge, /OUTBOX_PERSISTENCE_FAILED/);
  assert.match(bridge, /inMemoryHybridOutbox\.splice\(idx, 1\)/);

  // Integrity Checksum & V2 Envelope
  assert.match(bridge, /function computeOutboxChecksum/);
  assert.match(bridge, /interface DurableOutboxEnvelopeV2/);
  assert.match(bridge, /schemaVersion: 2/);
  assert.match(bridge, /version: "v2"/);
  assert.match(bridge, /checksum mismatch in stored envelope/i);

  // Metrics without sensitive PII
  assert.match(bridge, /function getHybridOutboxMetrics/);
  assert.match(bridge, /function clearInMemoryHybridOutbox/);
});
