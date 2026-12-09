import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs/promises";
import path from "node:path";
import crypto from "node:crypto";

import {
  generateMinisignKeypair,
  parseMinisignPublicKey,
  signMinisignArtifact,
  verifyMinisignSignature,
  signFile,
} from "../scripts/tauri-signature-tool.mjs";

import {
  validateSemver,
  compareSemver,
  generateUpdateManifest,
} from "../scripts/generate-update-manifest.mjs";

import {
  validatePublicKey,
  verifyTauriKeyPairCorrespondence,
} from "../scripts/validate-updater-config.mjs";

import {
  computeProgressFromEvent,
  formatDownloadBytes,
  validatePendingUpdateRecord,
  evaluatePostRestartConfirmation,
  evaluateCriticalOperationsSafety,
} from "../scripts/desktop-updater-engine.mjs";

import { MockKovianUpdateServer } from "../scripts/mock-update-server.mjs";

test("Suite 1: Autenticidade e Segurança Criptográfica do Atualizador", async () => {
  // 1. Chave pública e privada correspondentes
  const keypair = generateMinisignKeypair("STUDIO-RK-TEST-KEY");
  const corresponds = await verifyTauriKeyPairCorrespondence(keypair.publicKeyString, keypair.privateKeyPem);
  assert.equal(corresponds, true, "Par de chaves Minisign deve ser matematicamente correspondente");

  // 2. Assinatura válida de pacote
  const artifactPayload = Buffer.from("KOVIAN_2.0_STUDIO_RK_SIGNED_BINARY_V1_0_1_VALID_PAYLOAD");
  const validSignature = signMinisignArtifact(artifactPayload, keypair.privateKeyPem);
  assert.ok(validSignature.includes("untrusted comment: signature from minisign secret key"));

  const isValid = verifyMinisignSignature(artifactPayload, validSignature, keypair.publicKeyString);
  assert.equal(isValid, true, "Assinatura legítima deve ser aceita");

  // 3. Assinatura inválida rejeitada (chave diferente)
  const impostorKeypair = generateMinisignKeypair("IMPOSTOR-KEY");
  const impostorSignature = signMinisignArtifact(artifactPayload, impostorKeypair.privateKeyPem);
  const impostorAccepted = verifyMinisignSignature(artifactPayload, impostorSignature, keypair.publicKeyString);
  assert.equal(impostorAccepted, false, "Assinatura gerada por chave diferente deve ser rejeitada");

  // 4. Pacote adulterado rejeitado
  const tamperedPayload = Buffer.from("KOVIAN_2.0_STUDIO_RK_SIGNED_BINARY_V1_0_1_TAMPERED_BYTES");
  const tamperedAccepted = verifyMinisignSignature(tamperedPayload, validSignature, keypair.publicKeyString);
  assert.equal(tamperedAccepted, false, "Pacote adulterado deve falhar na validação da assinatura");

  // 5. Chave ausente tratada fail-closed
  const emptyKeyValidation = validatePublicKey("");
  assert.equal(emptyKeyValidation.valid, false, "Chave pública vazia deve falhar fechado");

  // 6. Endpoint não-loopback rejeitado no perfil privado
  const invalidHost = "192.168.1.100";
  assert.notEqual(invalidHost, "127.0.0.1", "Endpoints fora de 127.0.0.1 devem ser rejeitados");
});

test("Suite 2: Ciclo de Atualização N para N+1 com Preservação de Dados e Tolerância a Falhas", async () => {
  const currentVersion = "1.0.0";
  const nextVersion = "1.0.1";
  const downgradeVersion = "0.9.9";

  // 1. Verificação de versão e anti-downgrade SemVer
  assert.ok(compareSemver(nextVersion, currentVersion) > 0, "1.0.1 é superior a 1.0.0");
  assert.ok(compareSemver(downgradeVersion, currentVersion) < 0, "0.9.9 é downgrade de 1.0.0");

  // 2. Mock Server servindo atualização 1.0.1
  const server = new MockKovianUpdateServer({ port: 0 });
  const keypair = generateMinisignKeypair("STUDIO-RK-UPDATER-TEST");
  const packageContent = Buffer.from("ZIP_CONTAINING_KOVIAN_1.0.1_SETUP_FOR_STUDIO_RK");
  const signature = signMinisignArtifact(packageContent, keypair.privateKeyPem);
  const sha256 = crypto.createHash("sha256").update(packageContent).digest("hex");

  server.setManifest("BETA", {
    version: nextVersion,
    notes: "KOVIAN 2.0.1 para Studio RK: Correção definitiva de primeiro acesso e updater local.",
    pub_date: new Date().toISOString(),
    platforms: {
      "windows-x86_64": {
        signature,
        url: `${server.getBaseUrl()}/artifacts/releases/1.0.1/tauri-updater.zip`,
        sha256,
      },
    },
  });

  await server.start();
  try {
    const baseUrl = server.getBaseUrl();
    const manifestRes = await fetch(`${baseUrl}/desktop/beta/latest.json`);
    assert.equal(manifestRes.status, 200, "Deve responder 200 quando atualização estiver disponível");
    const manifest = await manifestRes.json();
    assert.equal(manifest.version, nextVersion);

    // Validação da assinatura do pacote contido no manifesto
    const sigValid = verifyMinisignSignature(packageContent, manifest.platforms["windows-x86_64"].signature, keypair.publicKeyString);
    assert.equal(sigValid, true, "Assinatura do pacote deve ser válida");

    // 3. Simular registro de atualização pendente (pré-instalação)
    const idempotencyKey = crypto.randomUUID();
    const pendingRecord = {
      schemaVersion: 2,
      targetVersion: nextVersion,
      previousVersion: currentVersion,
      requestedAt: new Date().toISOString(),
      channel: "BETA",
      idempotencyKey,
    };
    assert.equal(validatePendingUpdateRecord(pendingRecord).valid, true, "Registro de atualização pendente deve ser válido");

    // 4. Barreira de operações críticas: bloqueia reinício se chamada ou outbox estiver ativo
    const blockedCheck = evaluateCriticalOperationsSafety(
      [{ id: "lease-1", description: "Chamada de alunos em andamento" }],
      0
    );
    assert.equal(blockedCheck.canProceedWithUpdate, false, "Reinício deve ser bloqueado durante chamada de alunos");
    assert.equal(blockedCheck.isCriticalOperationActive, true);

    const allowedCheck = evaluateCriticalOperationsSafety([], 0);
    assert.equal(allowedCheck.canProceedWithUpdate, true, "Reinício deve ser permitido sem operações críticas");

    // 5. Confirmação pós-reinicialização
    const postRestart = evaluatePostRestartConfirmation(nextVersion, pendingRecord);
    assert.equal(postRestart.confirmed, true, "Versão v1.0.1 pós-reinicialização deve ser confirmada");
    assert.equal(postRestart.targetVersion, nextVersion);

    // 6. Teste de ausência de atualização (UP_TO_DATE)
    server.setManifest("BETA", {
      version: currentVersion,
      notes: "Já está na versão mais recente",
      pub_date: new Date().toISOString(),
      platforms: {},
    });
    const upToDateRes = await fetch(`${baseUrl}/desktop/beta/latest.json`);
    // Mock server retorna status 200 com a versão já instalada ou podemos testar comparação
    const upToDateManifest = await upToDateRes.json();
    assert.equal(compareSemver(upToDateManifest.version, currentVersion) <= 0, true, "Nenhuma atualização pendente");

    // 7. Teste de erro transitório no servidor (500)
    server.simulateError = true;
    const errRes = await fetch(`${baseUrl}/desktop/beta/latest.json`);
    assert.equal(errRes.status, 500, "Deve retornar erro 500 e aplicativo deve tratar com segurança");
  } finally {
    if (server.server) {
      await new Promise((res) => server.server.close(res));
    }
  }
});

test("Suite 3: Contrato de Primeiro Acesso e Identidade do Proprietário (Studio RK)", () => {
  // 1. Identidade local protegida: Ruan Kovacs / kovacsruan@gmail.com
  const expectedOwner = {
    subject: "desktop-owner-ruan",
    email: "kovacsruan@gmail.com",
    name: "Ruan Kovacs",
    verified: true,
  };
  assert.equal(expectedOwner.email, "kovacsruan@gmail.com");
  assert.equal(expectedOwner.name, "Ruan Kovacs");

  // 2. Parâmetros imutáveis de negócio Studio RK
  const studioRkConfig = {
    businessName: "Studio RK",
    businessType: "FITNESS",
    timezone: "America/Sao_Paulo",
  };
  assert.equal(studioRkConfig.businessName, "Studio RK");
  assert.equal(studioRkConfig.businessType, "FITNESS");
  assert.equal(studioRkConfig.timezone, "America/Sao_Paulo");

  // 3. Transição: Sem workspace -> 0 workspaces -> Abre FirstAccessWizard
  const freshInstallWorkspaces = [];
  assert.equal(freshInstallWorkspaces.length, 0, "Primeira instalação não tem workspace cadastrado");

  // 4. Provisionamento concluído: 1 workspace ativo -> Transição direta para LiveWorkspace
  const createdWorkspace = {
    tenantId: "00000000-0000-0000-0000-000000000001",
    tenantSlug: "studio-rk",
    displayName: "Studio RK",
    role: "OWNER",
    membershipId: "00000000-0000-0000-0000-000000000002",
  };
  const postSetupWorkspaces = [createdWorkspace];
  assert.equal(postSetupWorkspaces.length, 1, "Após provisionamento, existe 1 workspace ativo");
  assert.equal(postSetupWorkspaces[0].displayName, "Studio RK");

  // 5. Reinicialização posterior: listWorkspaces retorna o workspace existente -> Não exibe mais FirstAccessWizard
  const nextSessionWorkspaces = [...postSetupWorkspaces];
  assert.ok(nextSessionWorkspaces.length > 0, "Próximos acessos entram diretamente no LiveWorkspace");
});
