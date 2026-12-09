import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs/promises";
import path from "node:path";
import crypto from "node:crypto";

import {
  validateSemver,
  compareSemver,
  generateUpdateManifest,
  ALLOWED_CHANNELS,
} from "../scripts/generate-update-manifest.mjs";

import {
  generateMinisignKeypair,
  signFile,
  verifyMinisignSignature,
} from "../scripts/tauri-signature-tool.mjs";

import { MockKovianUpdateServer } from "../scripts/mock-update-server.mjs";

import {
  evaluateSchemaCompatibility,
  verifyPreUpdateDbSafety,
  executeIsolatedRestoreValidation,
} from "../scripts/verify-update-db-safety.mjs";

import {
  configureTauriBuild,
  PROFILES,
} from "../scripts/configure-tauri-build.mjs";

import {
  computeProgressFromEvent,
  formatDownloadBytes,
  validatePendingUpdateRecord,
  evaluatePostRestartConfirmation,
  evaluateCriticalOperationsSafety,
  ALLOWED_UPDATER_LIFECYCLES,
} from "../scripts/desktop-updater-engine.mjs";

import {
  validatePublicKey,
  validateUpdaterConfig,
  verifyKeyPairCorrespondence,
  PLACEHOLDER_KEY_MARKERS,
} from "../scripts/validate-updater-config.mjs";

test("SemVer validator accepts standard versions and pre-releases, rejecting invalid formats", () => {
  assert.equal(Boolean(validateSemver("1.0.0")?.valid), true);
  assert.equal(Boolean(validateSemver("1.1.0-preview.1")?.valid), true);
  assert.equal(Boolean(validateSemver("2.0.0-beta.3")?.valid), true);
  assert.equal(Boolean(validateSemver("v1.0.0")?.valid), true);

  assert.equal(Boolean(validateSemver("")?.valid), false);
  assert.equal(Boolean(validateSemver("1.0")?.valid), false);
  assert.equal(Boolean(validateSemver("v1")?.valid), false);
  assert.equal(Boolean(validateSemver("1.0.0.0")?.valid), false);
  assert.equal(Boolean(validateSemver("beta-1.0.0")?.valid), false);
});

test("compareSemver correctly orders versions and enforces anti-downgrade", () => {
  assert.equal(compareSemver("1.0.0", "1.0.0"), 0);
  assert.equal(compareSemver("1.1.0", "1.0.0"), 1);
  assert.equal(compareSemver("1.0.0", "1.1.0"), -1);
  assert.equal(compareSemver("2.0.0", "1.9.9"), 1);

  // Downgrade protection: target < base returns negative
  assert.ok(compareSemver("0.9.9", "1.0.0") < 0);
});

test("generateUpdateManifest enforces all 10 governance requirements", async () => {
  const tmpDir = path.join(process.cwd(), "tmp", "test-manifest-" + Date.now());
  await fs.mkdir(tmpDir, { recursive: true });

  const dummyArtifact = path.join(tmpDir, "kovian_1.1.0_x64_en-US.msi.zip");
  const payload = Buffer.from("KOVIAN_TAURI_INSTALLER_PAYLOAD_V1_1_0");
  await fs.writeFile(dummyArtifact, payload);

  // Generate real keypair and valid signature file
  const keypair = generateMinisignKeypair("TEST_KEY");
  await signFile(dummyArtifact, keypair.privateKeyPem, `${dummyArtifact}.sig`);

  // Valid manifest generation with cryptographic signature verification
  const manifest = await generateUpdateManifest({
    version: "1.1.0",
    notes: "Release notes for 1.1.0 with Trainer Ruan updates",
    channel: "STABLE",
    target: "windows-x86_64",
    artifactPath: dummyArtifact,
    downloadUrl: "https://releases.kovian.com.br/desktop/kovian_1.1.0_x64_en-US.msi.zip",
    previousVersion: "1.0.0",
    publicKey: keypair.publicKeyString,
  });

  assert.equal(manifest.version, "1.1.0");
  assert.match(manifest.notes, /Trainer Ruan/);
  assert.ok(manifest.platforms["windows-x86_64"]);
  assert.equal(manifest.platforms["windows-x86_64"].url, "https://releases.kovian.com.br/desktop/kovian_1.1.0_x64_en-US.msi.zip");
  assert.equal(manifest.platforms["windows-x86_64"].sha256, crypto.createHash("sha256").update(payload).digest("hex"));

  // Reject non-HTTPS
  await assert.rejects(
    generateUpdateManifest({
      version: "1.1.0",
      notes: "Insecure URL",
      channel: "STABLE",
      target: "windows-x86_64",
      artifactPath: dummyArtifact,
      downloadUrl: "http://insecure.local/desktop/kovian_1.1.0_x64_en-US.msi.zip",
      publicKey: keypair.publicKeyString,
    }),
    /HTTPS/
  );

  // Reject downgrade
  await assert.rejects(
    generateUpdateManifest({
      version: "0.9.0",
      notes: "Downgrade attempt",
      channel: "STABLE",
      target: "windows-x86_64",
      artifactPath: dummyArtifact,
      downloadUrl: "https://releases.kovian.com.br/desktop/kovian_1.1.0_x64_en-US.msi.zip",
      previousVersion: "1.0.0",
      publicKey: keypair.publicKeyString,
    }),
    /downgrade/i
  );

  // Reject missing signature file
  const unsignedArtifact = path.join(tmpDir, "kovian_1.2.0_unsigned.zip");
  await fs.writeFile(unsignedArtifact, "unsigned");
  await assert.rejects(
    generateUpdateManifest({
      version: "1.2.0",
      notes: "Unsigned attempt",
      channel: "STABLE",
      target: "windows-x86_64",
      artifactPath: unsignedArtifact,
      downloadUrl: "https://releases.kovian.internal/desktop/kovian_1.2.0_unsigned.zip",
    }),
    /Arquivo de assinatura não encontrado/
  );

  // Enforce cryptographic verification in enforceSignatureVerification mode
  const { publicKeyString, privateKeyPem } = generateMinisignKeypair("VALID_STUDIO_RK_TEST_KEY");
  const testArtifact = path.join(tmpDir, "kovian_1.2.0_signed.zip");
  await fs.writeFile(testArtifact, "VALID_ARTIFACT_PAYLOAD_FOR_MANIFEST_TEST");
  await signFile(testArtifact, privateKeyPem, `${testArtifact}.sig`);

  // Rejects when enforceSignatureVerification is true but public key is missing
  await assert.rejects(
    generateUpdateManifest({
      version: "1.2.0",
      notes: "Missing key test",
      channel: "STABLE",
      target: "windows-x86_64",
      artifactPath: testArtifact,
      downloadUrl: "https://releases.kovian.com/desktop/kovian_1.2.0.zip",
      enforceSignatureVerification: true,
      minisignPublicKey: "",
    }),
    /Chave pública Minisign obrigatória não configurada/
  );

  // Signature verification is mandatory even when callers omit the legacy enforcement flag.
  const savedKeyForMissingTest = process.env.KOVIAN_UPDATER_PUBLIC_KEY;
  delete process.env.KOVIAN_UPDATER_PUBLIC_KEY;
  try {
    await assert.rejects(
      generateUpdateManifest({
        version: "1.2.0",
        notes: "Missing key without legacy flag",
        channel: "STABLE",
        target: "windows-x86_64",
        artifactPath: testArtifact,
        downloadUrl: "https://releases.kovian.com/desktop/kovian_1.2.0.zip",
      }),
      /Chave pública Minisign obrigatória não configurada/
    );
  } finally {
    if (savedKeyForMissingTest !== undefined) {
      process.env.KOVIAN_UPDATER_PUBLIC_KEY = savedKeyForMissingTest;
    }
  }

  const wrongKeypair = generateMinisignKeypair("WRONG_TEST_KEY");
  await assert.rejects(
    generateUpdateManifest({
      version: "1.2.0",
      notes: "Wrong key test",
      channel: "STABLE",
      target: "windows-x86_64",
      artifactPath: testArtifact,
      downloadUrl: "https://releases.kovian.com/desktop/kovian_1.2.0.zip",
      publicKey: wrongKeypair.publicKeyString,
    }),
    /assinatura digital Minisign Ed25519 não confere/
  );

  // Reject URL credentials and fragments even when transport uses HTTPS.
  await assert.rejects(
    generateUpdateManifest({
      version: "1.2.0",
      notes: "Credential-bearing URL",
      channel: "STABLE",
      target: "windows-x86_64",
      artifactPath: testArtifact,
      downloadUrl: "https://user:password@releases.kovian.com/desktop/file.zip#fragment",
      publicKey: publicKeyString,
    }),
    /sem credenciais ou fragmento/
  );

  // Succeeds only when signature is verified against the exact artifact bytes.
  const verifiedManifest = await generateUpdateManifest({
    version: "1.2.0",
    notes: "Verified test",
    channel: "STABLE",
    target: "windows-x86_64",
    artifactPath: testArtifact,
    downloadUrl: "https://releases.kovian.com/desktop/kovian_1.2.0.zip",
    enforceSignatureVerification: true,
    minisignPublicKey: publicKeyString,
  });
  assert.equal(verifiedManifest.version, "1.2.0");
  assert.ok(verifiedManifest.platforms["windows-x86_64"].signature.length > 0);

  // Clean up
  await fs.rm(tmpDir, { recursive: true, force: true });
});

test("Minisign cryptographic tool signs and verifies artifacts, rejecting tampered payloads and signatures", async () => {
  const tmpDir = path.join(process.cwd(), "tmp", "test-minisign-" + Date.now());
  await fs.mkdir(tmpDir, { recursive: true });

  const testFile = path.join(tmpDir, "release-package.bin");
  const testPayload = Buffer.from("GENUINE_KOVIAN_DESKTOP_PACKAGE_CONTENT_V1");
  await fs.writeFile(testFile, testPayload);

  // 1. Generate keypair
  const keypair = generateMinisignKeypair("TEST_KEY_PROMPT23");
  assert.ok(keypair.publicKeyBase64.length >= 32);
  assert.match(keypair.publicKeyString, /untrusted comment: minisign public key/);

  // 2. Sign artifact
  const sigContent = await signFile(testFile, keypair.privateKeyPem, `${testFile}.sig`);
  assert.match(sigContent, /untrusted comment: signature from minisign secret key/);

  // 3. Verify valid signature against valid file -> passes
  const verifyValid = verifyMinisignSignature(
    testPayload,
    sigContent,
    keypair.publicKeyString
  );
  assert.equal(verifyValid, true);

  // 4. Tampered artifact payload -> fails closed
  const tamperedPayload = Buffer.from("TAMPERED_KOVIAN_DESKTOP_PACKAGE_CONTENT_CORRUPTED");
  const verifyTamperedPayload = verifyMinisignSignature(
    tamperedPayload,
    sigContent,
    keypair.publicKeyString
  );
  assert.equal(verifyTamperedPayload, false);

  // 5. Tampered signature bytes -> fails closed
  const sigLines = sigContent.split("\n");
  if (sigLines[1]) {
    sigLines[1] = sigLines[1].split("").reverse().join("");
  }
  const tamperedSignature = sigLines.join("\n");
  const verifyTamperedSig = verifyMinisignSignature(
    testPayload,
    tamperedSignature,
    keypair.publicKeyString
  );
  assert.equal(verifyTamperedSig, false);

  // Clean up
  await fs.rm(tmpDir, { recursive: true, force: true });
});

test("Mock Update Server serves 200 (update available), 204 (up to date), 404, and 500 cleanly", async () => {
  const server = new MockKovianUpdateServer({ port: 0 });
  await server.start();
  const base = server.getBaseUrl();

  try {
    // 1. Query with older version -> 200 (Update available)
    const res200 = await fetch(`${base}/desktop/stable/windows-x86_64/1.0.0/latest.json`);
    assert.equal(res200.status, 200);
    const manifest = await res200.json();
    assert.equal(manifest.version, "1.1.0");
    assert.ok(manifest.platforms["windows-x86_64"]);

    // 2. Query with current version -> 204 (No Content / Up to date)
    const res204 = await fetch(`${base}/desktop/stable/windows-x86_64/1.1.0/latest.json`);
    assert.equal(res204.status, 204);

    // 3. Query non-existent channel or invalid route -> 404
    const res404 = await fetch(`${base}/desktop/invalid-channel/latest.json`);
    assert.equal(res404.status, 404);

    // 4. Query simulated 500 error route -> 500
    const res500 = await fetch(`${base}/simulated-error`);
    assert.equal(res500.status, 500);
  } finally {
    await server.stop();
  }
});

test("Database safety evaluation enforces expand-and-contract policy without destructive alterations", async () => {
  // Schema >= Required -> Passes
  const passCheck = evaluateSchemaCompatibility(30, 30);
  assert.equal(passCheck.compatible, true);

  const forwardCheck = evaluateSchemaCompatibility(31, 30);
  assert.equal(forwardCheck.compatible, true);

  // Schema < Required -> Fails closed
  const failCheck = evaluateSchemaCompatibility(29, 30);
  assert.equal(failCheck.compatible, false);
  assert.match(failCheck.reason, /inferior à exigida/);

  // Pre-update backup generation and verification
  const tmpBackupDir = path.join(process.cwd(), "tmp", "test-db-backup-" + Date.now());
  const safetyResult = await verifyPreUpdateDbSafety({
    targetVersion: "1.1.0",
    requiredSchemaVersion: 30,
    currentSchemaVersion: 30,
    backupDirectory: tmpBackupDir,
  });

  assert.equal(safetyResult.safe, true);
  assert.equal(safetyResult.status, "READY_FOR_UPDATE");
  assert.ok(safetyResult.backupManifest?.verified);
  assert.ok(safetyResult.backupManifest?.path);

  // Clean up
  await fs.rm(tmpBackupDir, { recursive: true, force: true });
});

test("Spring Boot KovianAutoUpdateService and DesktopRuntimeController preserve contract specifications", async () => {
  const javaService = await fs.readFile(
    path.join(process.cwd(), "apps/api/src/main/java/com/kovian/api/desktop/KovianAutoUpdateService.java"),
    "utf8"
  );
  const javaController = await fs.readFile(
    path.join(process.cwd(), "apps/api/src/main/java/com/kovian/api/desktop/DesktopRuntimeController.java"),
    "utf8"
  );

  // Enforces anti-downgrade
  assert.match(javaService, /DOWNGRADE_BLOCKED/);

  // Enforces active-session protection
  assert.match(javaService, /RESTART_BLOCKED_ACTIVE_SESSION/);

  // Enforces independent cycles policy: updater never mutates DB directly
  assert.match(javaService, /desktopUpdaterCanMutateDatabaseDirectly/);
  assert.match(javaService, /FLYWAY_VERSIONED_EXPAND_AND_CONTRACT/);

  // Controller endpoints
  assert.match(javaController, /@GetMapping\("\/auto-update\/status"\)/);
  assert.match(javaController, /@PutMapping\("\/auto-update\/channel"\)/);
  assert.match(javaController, /@PostMapping\("\/auto-update\/check"\)/);
  assert.match(javaController, /@PostMapping\("\/auto-update\/decision"\)/);
  assert.match(javaController, /@PostMapping\("\/auto-update\/confirm"\)/);
  assert.match(javaController, /@GetMapping\("\/auto-update\/history"\)/);

  // AutoUpdateService strict confirmation & no premature installedVersion
  assert.match(javaService, /confirmInstallation/);
  assert.match(javaService, /INSTALL_REQUESTED/);
  assert.match(javaService, /INSTALLATION_NOT_CONFIRMED/);
});

test("Tauri configuration preserves updater inactive state for unprovisioned installations", async () => {
  const config = JSON.parse(
    await fs.readFile(path.join(process.cwd(), "src-tauri/tauri.conf.json"), "utf8")
  );

  assert.equal(config.bundle?.createUpdaterArtifacts, false);
  assert.deepEqual(config.bundle?.targets, ["msi", "nsis"]);
  assert.equal(config.plugins?.updater?.pubkey, "");
  assert.deepEqual(config.plugins?.updater?.endpoints, []);
  assert.ok(
    config.bundle?.resources?.some((r) => r.includes("kovian-api-0.1.0-SNAPSHOT.jar")),
    "Backend JAR must be registered in bundle.resources"
  );
});

test("configureTauriBuild correctly handles PRIVATE_FIRST_INSTALL and AUTO_UPDATE profiles", async () => {
  const tmpOutPrivate = path.join(process.cwd(), "tmp", `test-tauri-private-${Date.now()}.json`);
  const tmpOutAuto = path.join(process.cwd(), "tmp", `test-tauri-auto-${Date.now()}.json`);
  await fs.mkdir(path.join(process.cwd(), "tmp"), { recursive: true });

  try {
    // 1. Private First Install: Updater disabled, no artifacts, no placeholders
    const privateRes = await configureTauriBuild({
      profile: PROFILES.PRIVATE_FIRST_INSTALL,
      outputPath: tmpOutPrivate,
    });

    assert.equal(privateRes.updaterActive, false);
    assert.equal(privateRes.config.bundle.createUpdaterArtifacts, false);
    assert.deepEqual(privateRes.config.plugins.updater.endpoints, []);
    assert.equal(privateRes.config.plugins.updater.pubkey, "");
    const backendResources = privateRes.config.bundle.resources.filter((resource) => resource.endsWith("kovian-api-0.1.0-SNAPSHOT.jar"));
    assert.deepEqual(backendResources, ["../artifacts/private-install/kovian-api-0.1.0-SNAPSHOT.jar"]);
    assert.ok(
      privateRes.config.bundle.resources.some((r) => r.includes("kovian-api-0.1.0-SNAPSHOT.jar"))
    );

    // 2. Auto Update rejects placeholder keys
    await assert.rejects(
      async () => {
        await configureTauriBuild({
          profile: PROFILES.AUTO_UPDATE,
          outputPath: tmpOutAuto,
          env: {
            KOVIAN_UPDATER_PUBLIC_KEY: "dW50cnVzdGVkIGNvbW1lbnQ6IG1pbmlzaWduIHB1YmxpYyBrZXk6IEtPVklBTi1QUklWQVRFCkRXUytvV21zNW5Jb3pvSEd0b3g1dDNuVGdOaEZwTG1qY3hOUHkzbUtjNms9Cg==",
            KOVIAN_UPDATER_ENDPOINT: "https://releases.kovian.com/desktop/latest.json",
          },
        });
      },
      /marcador de teste\/placeholder proibido/
    );

    // 3. Auto Update rejects missing or non-HTTPS endpoint
    const validKp = generateMinisignKeypair("VALID_STUDIO_RK_PROD_KEY");
    await assert.rejects(
      async () => {
        await configureTauriBuild({
          profile: PROFILES.AUTO_UPDATE,
          outputPath: tmpOutAuto,
          env: {
            KOVIAN_UPDATER_PUBLIC_KEY: validKp.publicKeyString,
            KOVIAN_UPDATER_ENDPOINT: "http://insecure.kovian.com/desktop/latest.json",
          },
        });
      },
      /Endpoint HTTPS público obrigatório/
    );

    // 4. Release builds reject loopback endpoints even when they use HTTPS.
    await assert.rejects(
      async () => configureTauriBuild({
        profile: PROFILES.AUTO_UPDATE,
        outputPath: tmpOutAuto,
        env: {
          KOVIAN_UPDATER_PUBLIC_KEY: validKp.publicKeyString,
          TAURI_SIGNING_PRIVATE_KEY: validKp.privateKeyPem,
          KOVIAN_UPDATER_ENDPOINT: "https://localhost/api/updates/latest.json",
        },
      }),
      /Endpoint HTTPS público obrigatório/
    );

    // 5. Auto Update succeeds with legitimate key and endpoint
    const autoRes = await configureTauriBuild({
      profile: PROFILES.AUTO_UPDATE,
      outputPath: tmpOutAuto,
      env: {
        KOVIAN_UPDATER_PUBLIC_KEY: validKp.publicKeyString,
        TAURI_SIGNING_PRIVATE_KEY: validKp.privateKeyPem,
        KOVIAN_UPDATER_ENDPOINT: "https://releases.kovian.com/desktop/latest.json",
      },
    });

    assert.equal(autoRes.updaterActive, true);
    assert.equal(autoRes.config.bundle.createUpdaterArtifacts, true);
    assert.deepEqual(autoRes.config.plugins.updater.endpoints, [
      "https://releases.kovian.com/desktop/latest.json",
    ]);
    assert.equal(autoRes.config.plugins.updater.requireSignedVersion, true);
    assert.equal(autoRes.config.plugins.updater.allowDowngrades, false);
  } finally {
    await fs.rm(tmpOutPrivate, { force: true }).catch(() => {});
    await fs.rm(tmpOutAuto, { force: true }).catch(() => {});
  }
});

test("configureTauriBuild correctly handles PRIVATE_LOCAL_AUTO_UPDATE profile", async () => {
  const tmpOutLocal = path.join(process.cwd(), "tmp", `test-tauri-local-${Date.now()}.json`);
  await fs.mkdir(path.join(process.cwd(), "tmp"), { recursive: true });
  const validKp = generateMinisignKeypair("STUDIO_RK_LOCAL_KEY");

  try {
    // 1. Rejects external/LAN endpoint
    await assert.rejects(
      async () => {
        await configureTauriBuild({
          profile: PROFILES.PRIVATE_LOCAL_AUTO_UPDATE,
          outputPath: tmpOutLocal,
          env: {
            KOVIAN_UPDATER_PUBLIC_KEY: validKp.publicKeyString,
            KOVIAN_UPDATER_ENDPOINT: "http://192.168.1.100:18741/api/updates/tauri/test/latest.json",
          },
        });
      },
      /O endpoint local deve utilizar estritamente loopback/
    );

    // 2. Rejects placeholder keys
    await assert.rejects(
      async () => {
        await configureTauriBuild({
          profile: PROFILES.PRIVATE_LOCAL_AUTO_UPDATE,
          outputPath: tmpOutLocal,
          env: {
            KOVIAN_UPDATER_PUBLIC_KEY: "dW50cnVzdGVkIGNvbW1lbnQ6IG1pbmlzaWduIHB1YmxpYyBrZXk6IEtPVklBTi1QUklWQVRFCkRXUytvV21zNW5Jb3pvSEd0b3g1dDNuVGdOaEZwTG1qY3hOUHkzbUtjNms9Cg==",
          },
        });
      },
      /marcador de teste\/placeholder proibido/
    );

    // 3. Succeeds with loopback endpoint and valid key
    const localRes = await configureTauriBuild({
      profile: PROFILES.PRIVATE_LOCAL_AUTO_UPDATE,
      outputPath: tmpOutLocal,
      env: {
        KOVIAN_UPDATER_PUBLIC_KEY: validKp.publicKeyString,
        TAURI_SIGNING_PRIVATE_KEY: validKp.privateKeyPem,
      },
    });

    assert.equal(localRes.updaterActive, true);
    assert.equal(localRes.config.bundle.createUpdaterArtifacts, true);
    assert.deepEqual(localRes.config.plugins.updater.endpoints, [
      "http://127.0.0.1:18741/api/updates/tauri/{{target}}/{{current_version}}/latest.json?channel=beta",
    ]);
    assert.equal(localRes.config.plugins.updater.requireSignedVersion, true);
    assert.equal(localRes.config.plugins.updater.allowDowngrades, false);
    assert.equal(localRes.config.plugins.updater.dangerousInsecureTransportProtocol, true);

    // 4. validateUpdaterConfig validates local auto update configuration
    const valResult = validateUpdaterConfig(localRes.config.plugins.updater, {
      profile: "PRIVATE_LOCAL_AUTO_UPDATE",
      privateKeyPem: validKp.privateKeyPem,
    });
    assert.equal(valResult.valid, true);
    assert.equal(valResult.errors.length, 0);
  } finally {
    await fs.rm(tmpOutLocal, { force: true }).catch(() => {});
  }
});

test("AutoUpdateSettingsPanel is mounted and conforms to management module contract", async () => {
  const authGate = await fs.readFile(
    path.join(process.cwd(), "src/AuthGate.tsx"),
    "utf8"
  );
  const panelSource = await fs.readFile(
    path.join(process.cwd(), "src/components/AutoUpdateSettingsPanel.tsx"),
    "utf8"
  );

  assert.match(authGate, /const AutoUpdateSettingsPanel = lazy\(/);
  assert.match(authGate, /<AutoUpdateSettingsPanel/);

  assert.match(panelSource, /data-module="management"/);
  assert.match(panelSource, /data-testid="auto-update-settings-panel"/);
  assert.match(panelSource, /Atualização Automática & Governança de Versões/);
  assert.match(panelSource, /Canal de Atualização/);
  assert.match(panelSource, /Ed25519 Minisign/);
  assert.match(panelSource, /REINÍCIO BLOQUEADO/);
});

test("AutoUpdateSettingsPanel respects isUpdaterDisabled and suppresses remote checks and channel toggles in private install", async () => {
  const panelSource = await fs.readFile(
    path.join(process.cwd(), "src/components/AutoUpdateSettingsPanel.tsx"),
    "utf8"
  );
  assert.match(panelSource, /isUpdaterDisabled/);
  assert.match(panelSource, /Primeira Instalação Privada/);
  assert.match(panelSource, /Atualização Automática Desabilitada/);
});

test("computeProgressFromEvent tracks real download chunks and handles indeterminate stream", () => {
  // 1. Stream with known contentLength
  let progress = { downloadedBytes: 0, indeterminate: true };
  progress = computeProgressFromEvent(progress, {
    event: "Started",
    data: { contentLength: 10_000_000 },
  });
  assert.equal(progress.downloadedBytes, 0);
  assert.equal(progress.totalBytes, 10_000_000);
  assert.equal(progress.percentage, 0);
  assert.equal(progress.indeterminate, false);

  progress = computeProgressFromEvent(progress, {
    event: "Progress",
    data: { chunkLength: 2_500_000 },
  });
  assert.equal(progress.downloadedBytes, 2_500_000);
  assert.equal(progress.percentage, 25);
  assert.equal(progress.indeterminate, false);

  progress = computeProgressFromEvent(progress, {
    event: "Progress",
    data: { chunkLength: 5_000_000 },
  });
  assert.equal(progress.downloadedBytes, 7_500_000);
  assert.equal(progress.percentage, 75);

  progress = computeProgressFromEvent(progress, { event: "Finished" });
  assert.equal(progress.downloadedBytes, 10_000_000);
  assert.equal(progress.percentage, 100);
  assert.equal(progress.indeterminate, false);

  // 2. Stream with unknown contentLength (indeterminate chunked transfer)
  let indet = { downloadedBytes: 0, indeterminate: true };
  indet = computeProgressFromEvent(indet, { event: "Started", data: {} });
  assert.equal(indet.downloadedBytes, 0);
  assert.equal(indet.totalBytes, undefined);
  assert.equal(indet.percentage, undefined);
  assert.equal(indet.indeterminate, true);

  indet = computeProgressFromEvent(indet, {
    event: "Progress",
    data: { chunkLength: 524_288 },
  });
  assert.equal(indet.downloadedBytes, 524_288);
  assert.equal(indet.totalBytes, undefined);
  assert.equal(indet.percentage, undefined);
  assert.equal(indet.indeterminate, true);

  indet = computeProgressFromEvent(indet, { event: "Finished" });
  assert.equal(indet.percentage, 100);
  assert.equal(indet.indeterminate, false);
});

test("formatDownloadBytes formats byte measurements into standard engineering units", () => {
  assert.equal(formatDownloadBytes(0), "0 B");
  assert.equal(formatDownloadBytes(512), "512 B");
  assert.equal(formatDownloadBytes(2048), "2.0 KB");
  assert.equal(formatDownloadBytes(10_485_760), "10.0 MB");
  assert.equal(formatDownloadBytes(-5), "0 B");
  assert.equal(formatDownloadBytes(NaN), "0 B");
});

test("Pending update persistence and post-restart version confirmation evaluate correctly", () => {
  // Validation of record
  assert.equal(
    validatePendingUpdateRecord({
      targetVersion: "1.1.0",
      previousVersion: "1.0.0",
      requestedAt: new Date().toISOString(),
      idempotencyKey: "test-key-123",
    }).valid,
    true
  );

  assert.equal(validatePendingUpdateRecord(null).valid, false);
  assert.equal(validatePendingUpdateRecord({}).valid, false);
  assert.equal(
    validatePendingUpdateRecord({ targetVersion: "1.1.0" }).valid,
    false
  );

  // Post-restart evaluation: none pending
  const noPending = evaluatePostRestartConfirmation("1.0.0", null);
  assert.equal(noPending.confirmed, false);
  assert.equal(noPending.status, "NONE_PENDING");

  // Post-restart evaluation: version matches target -> success
  const success = evaluatePostRestartConfirmation("1.1.0", {
    targetVersion: "1.1.0",
    previousVersion: "1.0.0",
    requestedAt: new Date().toISOString(),
  });
  assert.equal(success.confirmed, true);
  assert.equal(success.status, "INSTALLED_SUCCESSFULLY");
  assert.equal(success.targetVersion, "1.1.0");

  // Post-restart evaluation: version does not match -> unconfirmed
  const unconfirmed = evaluatePostRestartConfirmation("1.0.0", {
    targetVersion: "1.1.0",
    previousVersion: "1.0.0",
    requestedAt: new Date().toISOString(),
  });
  assert.equal(unconfirmed.confirmed, false);
  assert.equal(unconfirmed.status, "INSTALLATION_NOT_CONFIRMED");
  assert.match(unconfirmed.error, /diverge/);
});

test("AutoUpdateSettingsPanel eliminates simulated timers and binds to real native updater", async () => {
  const panelSource = await fs.readFile(
    path.join(process.cwd(), "src/components/AutoUpdateSettingsPanel.tsx"),
    "utf8"
  );

  // Prohibit synthetic progress intervals
  assert.doesNotMatch(panelSource, /window\.setInterval/);
  assert.doesNotMatch(panelSource, /6 \* 60 \* 60 \* 1000/);
  assert.doesNotMatch(panelSource, /setSimulatedInstallProgress/);

  // Prohibit fake manual session simulation checkbox
  assert.doesNotMatch(panelSource, /critical-session-check/);
  assert.doesNotMatch(panelSource, /Simular sessão ativa\/ocupada/);

  // Require real native bindings and critical operations guard
  assert.match(panelSource, /import \{[^}]*checkNativeUpdate[^}]*\} from "\.\.\/lib\/desktopUpdater"/);
  assert.match(panelSource, /import \{[^}]*downloadNativeUpdate[^}]*\} from "\.\.\/lib\/desktopUpdater"/);
  assert.match(panelSource, /import \{[^}]*installDownloadedNativeUpdate[^}]*\} from "\.\.\/lib\/desktopUpdater"/);
  assert.match(panelSource, /import \{[^}]*checkPostRestartConfirmation[^}]*\} from "\.\.\/lib\/desktopUpdater"/);
  assert.match(panelSource, /useCriticalOperations/);
  assert.match(panelSource, /criticalStatus\.canProceedWithUpdate/);
  assert.match(panelSource, /realDownloadProgress/);
  assert.match(panelSource, /Modo Navegador Web/);
});

test("Native updater service and Rust host export required lifecycle and restart command", async () => {
  const updaterSource = await fs.readFile(
    path.join(process.cwd(), "src/lib/desktopUpdater.ts"),
    "utf8"
  );
  const mainRs = await fs.readFile(
    path.join(process.cwd(), "src-tauri/src/main.rs"),
    "utf8"
  );

  // TypeScript native updater contracts
  assert.match(updaterSource, /@tauri-apps\/plugin-updater/);
  assert.match(updaterSource, /checkNativeUpdate/);
  assert.match(updaterSource, /downloadNativeUpdate/);
  assert.match(updaterSource, /installDownloadedNativeUpdate/);
  assert.match(updaterSource, /downloadAndInstallNativeUpdate/);
  assert.match(updaterSource, /checkPostRestartConfirmation/);
  assert.match(updaterSource, /bootstrapDesktopUpdater/);
  assert.match(updaterSource, /getLastReconciliationResult/);
  assert.match(updaterSource, /checkCriticalOperationsStatus/);
  assert.match(updaterSource, /saveDesktopPendingUpdateRaw/);
  assert.match(updaterSource, /confirmDesktopAutoUpdateInstallation/);
  assert.match(updaterSource, /closePendingUpdate/);
  assert.match(updaterSource, /isOperationInProgress/);
  assert.match(updaterSource, /UPDATER_NOT_AVAILABLE/);

  // Rust host desktop_restart_app and atomic pending commands
  assert.match(mainRs, /fn desktop_restart_app/);
  assert.match(mainRs, /terminate_managed_backend/);
  assert.match(mainRs, /app_handle\.restart/);
  assert.match(mainRs, /desktop_restart_app/);
  assert.match(mainRs, /desktop_updater_save_pending/);
  assert.match(mainRs, /desktop_updater_load_pending/);
  assert.match(mainRs, /desktop_updater_clear_pending/);
});

test("Operational safety evaluation enforces fail-closed and blocks updates during active operational leases", () => {
  // 1. Clean state: no active leases, 0 pending outbox
  const safe = evaluateCriticalOperationsSafety([], 0);
  assert.equal(safe.canProceedWithUpdate, true);
  assert.equal(safe.isCriticalOperationActive, false);
  assert.equal(safe.safetyStateKnown, true);
  assert.equal(safe.blockReason, undefined);

  // 2. Active workout lease blocks update
  const workoutBlocked = evaluateCriticalOperationsSafety([
    { id: "lease-1", module: "WORKOUT", description: "Prescrição de treino do aluno Carlos em andamento" }
  ], 0);
  assert.equal(workoutBlocked.canProceedWithUpdate, false);
  assert.equal(workoutBlocked.isCriticalOperationActive, true);
  assert.match(workoutBlocked.blockReason, /REINÍCIO BLOQUEADO/);
  assert.match(workoutBlocked.blockReason, /Carlos/);

  // 3. Pending hybrid outbox commands block update
  const outboxBlocked = evaluateCriticalOperationsSafety([], 3);
  assert.equal(outboxBlocked.canProceedWithUpdate, false);
  assert.equal(outboxBlocked.isCriticalOperationActive, true);
  assert.match(outboxBlocked.blockReason, /3 comandos Outbox pendentes de sincronização/);

  // 4. State inspection failure: strict fail-closed policy
  const inspectionFailed = evaluateCriticalOperationsSafety([], 0, true);
  assert.equal(inspectionFailed.canProceedWithUpdate, false);
  assert.equal(inspectionFailed.isCriticalOperationActive, true);
  assert.equal(inspectionFailed.safetyStateKnown, false);
  assert.match(inspectionFailed.blockReason, /fail-closed/);
});

test("AuthGate hooks bootstrapDesktopUpdater during application mount", async () => {
  const authGateSource = await fs.readFile(
    path.join(process.cwd(), "src/AuthGate.tsx"),
    "utf8"
  );
  assert.match(authGateSource, /bootstrapDesktopUpdater/);
  assert.match(authGateSource, /startDesktopAutoUpdateMonitor/);
});


test("Native updater monitor runs from the authenticated application root, stages updates in the background, and never auto-installs", async () => {
  const updaterSource = await fs.readFile(
    path.join(process.cwd(), "src", "lib", "desktopUpdater.ts"),
    "utf8"
  );
  const panelSource = await fs.readFile(
    path.join(process.cwd(), "src", "components", "AutoUpdateSettingsPanel.tsx"),
    "utf8"
  );

  assert.match(updaterSource, /export function startDesktopAutoUpdateMonitor/);
  assert.match(updaterSource, /getDesktopUpdaterRuntimeStatus/);
  assert.match(updaterSource, /getDesktopAutoUpdateStatus/);
  assert.match(updaterSource, /periodicCheckIntervalSeconds/);
  assert.match(updaterSource, /downloadNativeUpdate/);
  assert.match(updaterSource, /DESKTOP_UPDATE_STAGED_EVENT/);
  assert.match(updaterSource, /explicit installation approval is still required/);
  assert.match(panelSource, /getStagedNativeUpdateMetadata/);
  assert.match(panelSource, /DESKTOP_UPDATE_STAGED_EVENT/);
  assert.doesNotMatch(panelSource, /window\.setInterval/);
});

test("SemVer 2.0.0 Section 11 precedence comparator strictly handles pre-releases, numeric identifiers, and build metadata", () => {
  // Major, minor, patch progression
  assert.equal(compareSemver("1.0.0", "2.0.0"), -1);
  assert.equal(compareSemver("2.0.0", "1.0.0"), 1);
  assert.equal(compareSemver("2.1.0", "2.2.0"), -1);
  assert.equal(compareSemver("2.1.1", "2.1.2"), -1);

  // SemVer 2.0.0 spec example: 1.0.0-alpha < 1.0.0-alpha.1 < 1.0.0-alpha.beta < 1.0.0-beta < 1.0.0-beta.2 < 1.0.0-beta.11 < 1.0.0-rc.1 < 1.0.0
  const specChain = [
    "1.0.0-alpha",
    "1.0.0-alpha.1",
    "1.0.0-alpha.beta",
    "1.0.0-beta",
    "1.0.0-beta.2",
    "1.0.0-beta.11",
    "1.0.0-rc.1",
    "1.0.0",
  ];

  for (let i = 0; i < specChain.length - 1; i++) {
    const left = specChain[i];
    const right = specChain[i + 1];
    assert.equal(
      compareSemver(left, right),
      -1,
      `Expected ${left} < ${right} per SemVer 2.0.0 precedence`
    );
    assert.equal(
      compareSemver(right, left),
      1,
      `Expected ${right} > ${left} per SemVer 2.0.0 precedence`
    );
  }

  // Pre-release vs release: normal version always has higher precedence than pre-release
  assert.equal(compareSemver("1.0.0-beta", "1.0.0"), -1);
  assert.equal(compareSemver("1.0.0", "1.0.0-beta"), 1);

  // Build metadata is ignored per SemVer 2.0.0 Section 10
  assert.equal(compareSemver("1.0.0+build.1", "1.0.0+build.2"), 0);
  assert.equal(compareSemver("1.0.0-beta+exp.sha.5114f85", "1.0.0-beta+20130313144700"), 0);
  assert.equal(compareSemver("1.0.0+20130313144700", "1.0.0"), 0);
});

test("Updater configuration validator strictly detects placeholder public keys and enforces 42-byte Ed25519 Minisign format", () => {
  // Placeholder markers are rejected
  for (const marker of PLACEHOLDER_KEY_MARKERS) {
    const res = validatePublicKey(`untrusted comment: test\n${marker}\n`);
    assert.equal(res.valid, false);
    assert.equal(res.isPlaceholder, true);
    assert.match(res.reason, /marcador de teste\/placeholder/);
  }

  // Empty / missing key is rejected
  assert.equal(validatePublicKey("").valid, false);
  assert.equal(validatePublicKey("   ").valid, false);
  assert.equal(validatePublicKey(null).valid, false);

  // Corrupted base64 payload is rejected
  const corrupted = validatePublicKey("untrusted comment: test\n@@@corrupt@@@\n");
  assert.equal(corrupted.valid, false);

  // Valid real Minisign key is accepted and decodes 42-byte payload
  const validPair = generateMinisignKeypair("kovian release key");
  const validCheck = validatePublicKey(validPair.publicKeyString);
  assert.equal(validCheck.valid, true);
  assert.equal(validCheck.isPlaceholder, false);
  assert.equal(validCheck.rawPublicKey.length, 32);
  assert.ok(validCheck.keyIdHex && validCheck.keyIdHex.length === 16);
});

test("Updater configuration validator enforces cryptographic keypair correspondence and HTTPS endpoints", () => {
  const pairA = generateMinisignKeypair("kovian production key a");
  const pairB = generateMinisignKeypair("kovian production key b");

  // Keypair correspondence
  assert.equal(verifyKeyPairCorrespondence(pairA.publicKeyString, pairA.privateKeyPem), true);
  assert.equal(verifyKeyPairCorrespondence(pairA.publicKeyString, pairB.privateKeyPem), false);

  // Endpoint validation: HTTPS required, empty endpoints rejected
  const validConfig = {
    pubkey: pairA.publicKeyString,
    endpoints: ["https://releases.kovian.internal/desktop/stable/{{target}}/{{current_version}}/latest.json"],
  };
  const missingPrivateKey = validateUpdaterConfig(validConfig, { isProduction: true });
  assert.equal(missingPrivateKey.valid, false);
  assert.ok(missingPrivateKey.errors.some((e) => e.includes("TAURI_SIGNING_PRIVATE_KEY")));

  const productionKeyPair = generateMinisignKeypair("kovian production key");
  const validProduction = validateUpdaterConfig(validConfig, {
    isProduction: true,
    privateKeyPem: productionKeyPair.privateKeyPem,
  });
  // The configured test public key and production test private key are intentionally different.
  assert.equal(validProduction.valid, false);
  const matchingProduction = validateUpdaterConfig({
    pubkey: productionKeyPair.publicKeyString,
    endpoints: ["https://releases.kovian.com/desktop/latest.json"],
  }, {
    isProduction: true,
    privateKeyPem: productionKeyPair.privateKeyPem,
  });
  assert.equal(matchingProduction.valid, true);
  const loopbackProduction = validateUpdaterConfig({
    pubkey: productionKeyPair.publicKeyString,
    endpoints: ["https://localhost/api/updates/latest.json"],
  }, {
    isProduction: true,
    privateKeyPem: productionKeyPair.privateKeyPem,
  });
  assert.equal(loopbackProduction.valid, false);
  assert.ok(loopbackProduction.errors.some((error) => error.includes("HTTPS público")));
  const valResult = validateUpdaterConfig(validConfig, { isProduction: false });
  assert.equal(valResult.valid, true);
  assert.equal(valResult.errors.length, 0);

  // Non-HTTPS endpoint is rejected
  const insecureConfig = {
    pubkey: pairA.publicKeyString,
    endpoints: ["http://insecure.kovian.internal/latest.json"],
  };
  const insecureResult = validateUpdaterConfig(insecureConfig, { isProduction: false });
  assert.equal(insecureResult.valid, false);
  assert.ok(insecureResult.errors.some((e) => e.includes("HTTPS é obrigatório")));
});

test("Local desktop installer build supports explicit updater profiles and fail-closed signed package checks", async () => {
  const buildScript = await fs.readFile(path.join(process.cwd(), "scripts/build-windows-installer.ps1"), "utf8");
  assert.match(buildScript, /Profile = "PRIVATE_FIRST_INSTALL"/);
  assert.match(buildScript, /Channel = "BETA"/);
  assert.ok(buildScript.includes("configure-tauri-build.mjs --profile $Profile --channel $Channel"));
  assert.ok(buildScript.includes("tauri.auto-update.json"));
  assert.match(buildScript, /Empty Tauri updater package/);
  assert.match(buildScript, /signer sign --app-version \$appVersion/);
  assert.ok(buildScript.includes("verify-installers-sig.mjs"));
  assert.match(buildScript, /packageVersion/);
  assert.match(buildScript, /Verified and exported/);
  assert.match(buildScript, /validate-updater-config\.mjs --check-release/);

  const packageJson = JSON.parse(await fs.readFile(path.join(process.cwd(), "package.json"), "utf8"));
  assert.match(packageJson.scripts["build:windows:auto-update"], /-Profile AUTO_UPDATE -Channel BETA/);
});


test("desktop updater runtime metadata is embedded from the signed build configuration", async () => {
  const rustHost = await fs.readFile(path.join(process.cwd(), "src-tauri/src/main.rs"), "utf8");
  const statusStart = rustHost.indexOf("fn desktop_updater_status()");
  const statusEnd = rustHost.indexOf("fn atomic_write_file", statusStart);
  assert.ok(statusStart >= 0 && statusEnd > statusStart);
  const statusFunction = rustHost.slice(statusStart, statusEnd);
  assert.ok(statusFunction.includes('option_env!("KOVIAN_UPDATER_ENDPOINT")'));
  assert.ok(statusFunction.includes('option_env!("KOVIAN_UPDATER_PUBLIC_KEY")'));
  assert.ok(statusFunction.includes('option_env!("KOVIAN_UPDATER_CHANNEL")'));
  assert.doesNotMatch(statusFunction, /env::var/);

  const desktopConfig = await fs.readFile(path.join(process.cwd(), "apps/api/src/main/resources/application-desktop.yml"), "utf8");
  assert.ok(desktopConfig.includes("public-key: ${KOVIAN_UPDATER_PUBLIC_KEY:}"));
  assert.ok(desktopConfig.includes("endpoint: ${KOVIAN_UPDATER_ENDPOINT:}"));
  assert.ok(!desktopConfig.includes("KOVIAN-PRIVATE"));
  assert.ok(!desktopConfig.includes("127.0.0.1:18741"));
});

test("CI/CD workflow validates signing and exports real signed updater packages", async () => {
  const workflowContent = await fs.readFile(
    path.join(process.cwd(), ".github/workflows/windows-desktop-build.yml"),
    "utf8"
  );

  assert.match(workflowContent, /Validate updater configuration & cryptographic keys/);
  assert.ok(workflowContent.includes('TAURI_SIGNING_PRIVATE_KEY: ${{ secrets.TAURI_SIGNING_PRIVATE_KEY }}'));
  assert.ok(workflowContent.includes("node scripts/validate-updater-config.mjs --check-release"));
  assert.match(workflowContent, /Verify signed Tauri updater packages/);
  assert.match(workflowContent, /AUTO_UPDATE build produced no Tauri updater ZIP packages/);
  assert.match(workflowContent, /Unsigned or empty updater package/);
  assert.ok(workflowContent.includes("bundle/msi/*.zip"));
  assert.ok(workflowContent.includes("bundle/nsis/*.zip"));
  assert.ok(!workflowContent.includes("          - DEV"));
  assert.ok(!workflowContent.includes("          - PREVIEW"));
  assert.doesNotMatch(workflowContent, /publish_manifest/);
});

test("Desktop bridge durability enforces fail-closed behavior when update barrier is active", async () => {
  const bridgeSource = await fs.readFile(
    path.join(process.cwd(), "src/lib/desktopBridge.ts"),
    "utf8"
  );
  assert.match(bridgeSource, /isUpdateBarrierActive/);
  assert.match(bridgeSource, /getUpdateBarrierReason/);
  assert.match(bridgeSource, /OPERAÇÃO BLOQUEADA/);

  const apiSource = await fs.readFile(
    path.join(process.cwd(), "src/lib/api.ts"),
    "utf8"
  );
  assert.match(apiSource, /isUpdateBarrierActive/);
  assert.match(apiSource, /runWithCriticalLease/);
});
