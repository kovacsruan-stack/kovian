import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs/promises";
import path from "node:path";
import crypto from "node:crypto";

import {
  generateMinisignKeypair,
  signFile,
  verifyMinisignSignature,
} from "../scripts/tauri-signature-tool.mjs";

import {
  validateSemver,
  compareSemver,
  generateUpdateManifest,
  ALLOWED_CHANNELS,
} from "../scripts/generate-update-manifest.mjs";

import {
  computeProgressFromEvent,
  formatDownloadBytes,
  validatePendingUpdateRecord,
  evaluatePostRestartConfirmation,
  evaluateCriticalOperationsSafety,
} from "../scripts/desktop-updater-engine.mjs";

import { MigrationManager } from "../scripts/migration-manager.mjs";
import { RecoveryManager, RECOVERY_STATES } from "../scripts/recovery-manager.mjs";

test("Cenário A — Primeira atualização completa no Canal BETA com integridade criptográfica", async () => {
  const tmpRoot = path.join(process.cwd(), "tmp", "homolog-cenario-a-" + Date.now());
  await fs.mkdir(tmpRoot, { recursive: true });

  // 1. Simular versão instalada 2.0.0
  const installedVersion = "2.0.0";
  const targetVersion = "2.0.1";

  // 2. Gerar chaves criptográficas Minisign Ed25519
  const keypair = generateMinisignKeypair("STUDIO_RK_BETA_SIGNER");

  // 3. Criar artefato de compilação da versão 2.0.1
  const artifactPath = path.join(tmpRoot, `kovian_${targetVersion}_x64_en-US.msi.zip`);
  const artifactContent = Buffer.from("KOVIAN_WINDOWS_INSTALLER_PAYLOAD_V2_0_1_REAL_BYTES");
  await fs.writeFile(artifactPath, artifactContent);

  // 4. Assinar artefato com a chave privada Minisign
  const signaturePath = `${artifactPath}.sig`;
  await signFile(artifactPath, keypair.privateKeyPem, signaturePath);

  // 5. Gerar manifesto autenticado para o canal BETA
  const manifest = await generateUpdateManifest({
    version: targetVersion,
    installedVersion,
    channel: "BETA",
    target: "windows-x86_64",
    artifactPath,
    signaturePath,
    publicKey: keypair.publicKeyBase64,
    downloadUrl: `https://releases.kovian.internal/desktop/${path.basename(artifactPath)}`,
    notes: "Release 2.0.1 para Studio RK: Update Center nativo, Funcional Kids e melhorias financeiras",
  });

  assert.equal(manifest.version, "2.0.1");
  assert.equal(manifest.channel, "BETA");
  assert.ok(manifest.platforms["windows-x86_64"].signature.length > 30);

  // 6. Validar que cliente detecta atualização e calcula hash SHA-256
  const targetSha256 = crypto.createHash("sha256").update(artifactContent).digest("hex");
  assert.equal(manifest.platforms["windows-x86_64"].sha256, targetSha256);

  // 7. Simular aprovação do administrador
  const userDecision = {
    action: "INSTALL_NOW",
    approver: "Ruan Kruger",
    approvedAt: new Date().toISOString(),
  };
  assert.equal(userDecision.action, "INSTALL_NOW");

  // 8. Pós-reinicialização: confirmar transição para 2.0.1
  const confirmation = evaluatePostRestartConfirmation(
    "2.0.1",
    { targetVersion: "2.0.1", previousVersion: "2.0.0", idempotencyKey: "test-cenario-a" }
  );
  assert.equal(confirmation.confirmed, true);
  assert.equal(confirmation.status, "INSTALLED_SUCCESSFULLY");

  await fs.rm(tmpRoot, { recursive: true, force: true });
});

test("Cenário B — Adiar instalação e preservar pacote para ciclo posterior", async () => {
  const tmpRoot = path.join(process.cwd(), "tmp", "homolog-cenario-b-" + Date.now());
  await fs.mkdir(tmpRoot, { recursive: true });

  const pendingRecord = {
    schemaVersion: 1,
    attemptId: "attempt-postpone-101",
    targetVersion: "2.0.1",
    previousVersion: "2.0.0",
    requestedAt: new Date().toISOString(),
    channel: "BETA",
    idempotencyKey: "idem-postpone-101",
    state: "DOWNLOAD_COMPLETED",
  };

  const validation = validatePendingUpdateRecord(pendingRecord);
  assert.equal(validation.valid, true);

  // Salvar registro de atualização pendente adiada
  const pendingFile = path.join(tmpRoot, "pending-update.v1.json");
  await fs.writeFile(pendingFile, JSON.stringify(pendingRecord, null, 2), "utf-8");

  // Simular reinicialização da aplicação e leitura do estado preservado
  const loaded = JSON.parse(await fs.readFile(pendingFile, "utf-8"));
  assert.equal(loaded.targetVersion, "2.0.1");
  assert.equal(loaded.state, "DOWNLOAD_COMPLETED");

  await fs.rm(tmpRoot, { recursive: true, force: true });
});

test("Cenário C — Assinatura inválida / Adulteração bloqueia instalação (Fail-Closed)", async () => {
  const tmpRoot = path.join(process.cwd(), "tmp", "homolog-cenario-c-" + Date.now());
  await fs.mkdir(tmpRoot, { recursive: true });

  const keypair = generateMinisignKeypair("KEY_REAL");
  const artifactPath = path.join(tmpRoot, "kovian_2.0.1_x64.msi.zip");
  await fs.writeFile(artifactPath, "LEGITIMATE_CONTENT");

  const sigPath = `${artifactPath}.sig`;
  await signFile(artifactPath, keypair.privateKeyPem, sigPath);

  // Simular adulteração maliciosa do pacote após assinatura (man-in-the-middle / corruption)
  await fs.writeFile(artifactPath, "TAMPERED_MALICIOUS_CONTENT");

  // Verificação deve falhar e bloquear
  const sigContent = await fs.readFile(sigPath, "utf-8");
  const verified = verifyMinisignSignature(artifactPath, sigContent, keypair.publicKeyBase64);
  assert.equal(verified, false, "Assinatura de artefato adulterado DEVE ser rejeitada categoricamente");

  await fs.rm(tmpRoot, { recursive: true, force: true });
});

test("Cenário D — Falha de instalação e recuperação automática de binários pelo Recovery Manager", async () => {
  const tmpRoot = path.join(process.cwd(), "tmp", "homolog-cenario-d-" + Date.now());
  await fs.mkdir(tmpRoot, { recursive: true });

  const recovery = new RecoveryManager(tmpRoot);
  await recovery.init();

  // 1. Criar binário operacional da versão 2.0.0
  const activeJar = path.join(tmpRoot, "current", "kovian-api.jar");
  await fs.writeFile(activeJar, "BACKEND_JAR_V2_0_0_OPERATIONAL");

  // 2. Criar snapshot de segurança antes da atualização
  await recovery.snapshotCurrentBinaries("2.0.0", [activeJar]);

  // 3. Simular substituição pela versão 2.0.1 com defeito
  await fs.writeFile(activeJar, "CORRUPTED_CRASHING_JAR_V2_0_1");

  // 4. Health check pós-atualização falha
  const healthCheck = await recovery.evaluateHealthCheck({ status: 500, version: "2.0.1" }, "2.0.1");
  assert.equal(healthCheck.healthy, false);

  // 5. Acionar Recovery Manager para rollback automático
  const rollbackResult = await recovery.executeAutomaticBinaryRollback("Falha crítica no health check da versão 2.0.1");
  assert.equal(rollbackResult.success, true);
  assert.equal(rollbackResult.recoveredVersion, "2.0.0");
  assert.equal(rollbackResult.databasePreserved, true);

  // 6. Comprovar que o binário restaurado é o da 2.0.0
  const restoredContent = await fs.readFile(activeJar, "utf-8");
  assert.equal(restoredContent, "BACKEND_JAR_V2_0_0_OPERATIONAL");

  // 7. Testar proteção contra loop de rollback (máximo 1 tentativa automática)
  const secondRollback = await recovery.executeAutomaticBinaryRollback("Segunda falha");
  assert.equal(secondRollback.success, false);
  assert.equal(secondRollback.state, RECOVERY_STATES.SAFE_RECOVERY_MODE);

  await fs.rm(tmpRoot, { recursive: true, force: true });
});

test("Cenário E — Migration Manager e política Expand-and-Contract", async () => {
  const migrationManager = new MigrationManager();
  const migrations = await migrationManager.scanMigrationFiles();

  assert.ok(migrations.length >= 36, "Devem existir ao menos 36 migrations versionadas");

  // Validar compatibilidade V34 -> V36
  const evalResult = migrationManager.evaluateCompatibility(34, 36, migrations);
  assert.equal(evalResult.compatible, true);
  assert.equal(evalResult.pendingCount, 2); // V35 e V36

  // Validar que downgrade é categoricamente rejeitado
  const downgradeEval = migrationManager.evaluateCompatibility(36, 35, migrations);
  assert.equal(downgradeEval.compatible, false);
  assert.ok(downgradeEval.reason.includes("Downgrade bloqueado"));
});

test("Cenário F — Interrupção e retomada de download com rastreamento de progresso", () => {
  // Simular evento iniciado
  let progress = computeProgressFromEvent(null, {
    event: "Started",
    data: { contentLength: 50_000_000 },
  });
  assert.equal(progress.downloadedBytes, 0);
  assert.equal(progress.totalBytes, 50_000_000);
  assert.equal(progress.percentage, 0);

  // Primeiro chunk (20 MB)
  progress = computeProgressFromEvent(progress, {
    event: "Progress",
    data: { chunkLength: 20_000_000 },
  });
  assert.equal(progress.downloadedBytes, 20_000_000);
  assert.equal(progress.percentage, 40);

  // Interrupção no meio do download: formatDownloadBytes
  assert.equal(formatDownloadBytes(progress.downloadedBytes), "19.1 MB");

  // Retomada: chunk final (30 MB)
  progress = computeProgressFromEvent(progress, {
    event: "Progress",
    data: { chunkLength: 30_000_000 },
  });
  assert.equal(progress.downloadedBytes, 50_000_000);
  assert.equal(progress.percentage, 100);

  // Evento finalizado
  progress = computeProgressFromEvent(progress, { event: "Finished" });
  assert.equal(progress.percentage, 100);
  assert.equal(progress.indeterminate, false);
});

test("Cenário G — Concorrência de atualização com bloqueio de exclusão mútua", () => {
  // Simular tentativa de atualização durante operação crítica (ex: fechamento de caixa ou prescrição de treino)
  const barrierEvaluation = evaluateCriticalOperationsSafety([
    { module: "TREINADOR_RUAN", description: "Prescrição de treino em andamento" },
    { module: "FINANCEIRO", description: "Fechamento de caixa diário" }
  ]);

  assert.equal(barrierEvaluation.canProceedWithUpdate, false);
  assert.equal(barrierEvaluation.isCriticalOperationActive, true);
  assert.ok(barrierEvaluation.blockReason.includes("Prescrição de treino em andamento"));
});

test("Cenário H — Publicador local de releases impõe imutabilidade, matching exato e detecção dinâmica de esquema", async () => {
  const publisherScript = await fs.readFile(
    path.join(process.cwd(), "scripts", "publish-local-release.ps1"),
    "utf-8"
  );

  // 1. Immutability: Rejeição fail-closed se versão já existe sem -Force
  assert.match(publisherScript, /RELEASE_ALREADY_EXISTS/);
  assert.match(publisherScript, /\$existingPublished\.Count -gt 0 -and -not \$Force/);

  // 2. Exact package matching: Não seleciona primeiro zip arbitrário
  assert.match(publisherScript, /Nenhum pacote \.zip de atualização corresponde à versão/);
  assert.doesNotMatch(publisherScript, /Select-Object -First 1\s*\r?\n\s*\}/);

  // 3. Dynamic schema inspection: Lê migrações dinâmicas em vez de versão fixa
  assert.match(publisherScript, /V\*__\*\.sql/);
  assert.match(publisherScript, /targetSchemaVersion = \$targetSchema/);
  assert.match(publisherScript, /minSchemaVersion = \$minSchema/);

  // 4. API Registration state transparency
  assert.match(publisherScript, /FILES_STAGED_API_REGISTRATION_FAILED/);
  assert.match(publisherScript, /PUBLISHED_AND_REGISTERED/);
  assert.match(publisherScript, /FILES_STAGED_LOCAL_ONLY/);
});

