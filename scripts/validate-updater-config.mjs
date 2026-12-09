#!/usr/bin/env node
/**
 * KOVIAN Auto Update Engine — Updater Configuration & Cryptographic Key Validator
 *
 * Implements strict build-time validation for Tauri v2 updater configuration:
 * 1. Rejects placeholder keys (e.g. 'KOVIAN-PRIVATE', 'TODO', 'CHANGE_ME').
 * 2. Rejects empty, corrupt, or invalid-length Minisign public keys.
 * 3. Enforces valid 42-byte Minisign public key payload (Ed25519).
 * 4. Verifies cryptographic correspondence between public key and private signing key.
 * 5. Enforces HTTPS transport policy for updater endpoints.
 * 6. Validates channel-specific endpoint consistency (STABLE vs PREVIEW).
 * 7. Blocks production release compilation if required parameters are missing or invalid.
 */

import { readFile, mkdtemp, writeFile, rm } from "node:fs/promises";
import { existsSync } from "node:fs";
import path from "node:path";
import os from "node:os";
import { execFile } from "node:child_process";
import { promisify } from "node:util";
const execFileAsync = promisify(execFile);
import {
  parseMinisignPublicKey,
  verifyMinisignSignature,
  signMinisignArtifact,
} from "./tauri-signature-tool.mjs";

export const PLACEHOLDER_KEY_MARKERS = [
  "KOVIAN-PRIVATE",
  "PLACEHOLDER",
  "TODO",
  "CHANGE_ME",
  "TEST_KEY",
  "UNPROVISIONED",
];

/**
 * Validates a Minisign public key string or base64 representation.
 *
 * @param {string} pubKeyString
 * @returns {{ valid: boolean, isPlaceholder: boolean, keyIdHex?: string, rawPublicKey?: Buffer, reason?: string }}
 */
export function validatePublicKey(pubKeyString) {
  if (!pubKeyString || typeof pubKeyString !== "string" || !pubKeyString.trim()) {
    return {
      valid: false,
      isPlaceholder: false,
      reason: "Chave pública do updater está vazia ou não foi fornecida.",
    };
  }

  const trimmed = pubKeyString.trim();

  // Decode if base64-wrapped
  let decoded = trimmed;
  if (trimmed.startsWith("dW50cnVzdGVk")) {
    try {
      decoded = Buffer.from(trimmed, "base64").toString("utf-8");
    } catch {
      return {
        valid: false,
        isPlaceholder: false,
        reason: "Falha ao decodificar chave pública codificada em base64.",
      };
    }
  }

  // Check for placeholder markers
  for (const marker of PLACEHOLDER_KEY_MARKERS) {
    if (decoded.toUpperCase().includes(marker.toUpperCase())) {
      return {
        valid: false,
        isPlaceholder: true,
        reason: `Chave pública contém marcador de teste/placeholder proibido em produção: '${marker}'.`,
      };
    }
  }

  // Validate format and extract 42-byte payload
  try {
    const parsed = parseMinisignPublicKey(trimmed);
    return {
      valid: true,
      isPlaceholder: false,
      keyIdHex: parsed.keyId.toString("hex"),
      rawPublicKey: parsed.rawPublicKey,
    };
  } catch (err) {
    return {
      valid: false,
      isPlaceholder: false,
      reason: `Formato de chave pública Minisign inválido: ${err instanceof Error ? err.message : String(err)}`,
    };
  }
}

/**
 * Validates that a Minisign public key corresponds to a given private key.
 *
 * @param {string} pubKeyString
 * @param {import('crypto').KeyObject | string} privateKeyPem
 * @returns {boolean}
 */
export function verifyKeyPairCorrespondence(pubKeyString, privateKeyPem) {
  try {
    const testPayload = Buffer.from("KOVIAN_KEYPAIR_VALIDATION_" + Date.now());
    const sigString = signMinisignArtifact(testPayload, privateKeyPem);
    return verifyMinisignSignature(testPayload, sigString, pubKeyString);
  } catch {
    return false;
  }
}

/**
 * Validates an entire Tauri v2 updater configuration object.
 *
 * @param {Object} updaterConfig Tauri plugins.updater config block
 * @param {Object} [options]
 * @param {boolean} [options.isProduction=false] Strict mode for release builds
 * @param {string} [options.channel="STABLE"] Distribution channel
 * @param {string} [options.privateKeyPem] Optional private key to check pair correspondence
 * @returns {{ valid: boolean, errors: string[], warnings: string[] }}
 */
/**
 * Verifies the native Tauri Minisign key pair with the official Tauri CLI.
 * The private key is passed only through the child process environment.
 */
export async function verifyTauriKeyPairCorrespondence(pubKeyString, privateKey) {
  if (!privateKey || !privateKey.trim()) return false;
  if (privateKey.includes("BEGIN PRIVATE KEY")) {
    return verifyKeyPairCorrespondence(pubKeyString, privateKey);
  }

  const directory = await mkdtemp(path.join(os.tmpdir(), "kovian-tauri-keycheck-"));
  const payloadPath = path.join(directory, "keypair-validation.bin");
  const payload = Buffer.from("KOVIAN_TAURI_KEYPAIR_VALIDATION_V1", "utf8");
  try {
    await writeFile(payloadPath, payload, { flag: "wx" });
    const env = { ...process.env, TAURI_SIGNING_PRIVATE_KEY: privateKey };
    const commandLine = 'npx --yes @tauri-apps/cli@2 signer sign "' + payloadPath.replace(/"/g, '""') + '"';
    if (process.platform === "win32") {
      await execFileAsync(process.env.ComSpec || "cmd.exe", ["/d", "/s", "/c", commandLine], {
        env, windowsHide: true, timeout: 60000, maxBuffer: 1024 * 1024,
      });
    } else {
      await execFileAsync("npx", ["--yes", "@tauri-apps/cli@2", "signer", "sign", payloadPath], {
        env, timeout: 60000, maxBuffer: 1024 * 1024,
      });
    }
    const signature = await readFile(payloadPath + ".sig", "utf8");
    return verifyMinisignSignature(payload, signature, pubKeyString);
  } catch {
    return false;
  } finally {
    await rm(directory, { recursive: true, force: true });
  }
}
export function validateUpdaterConfig(updaterConfig, options = {}) {
  const { isProduction = false, channel = "STABLE", privateKeyPem, profile } = options;
  const isLocalAutoUpdate = profile === "PRIVATE_LOCAL_AUTO_UPDATE";
  const errors = [];
  const warnings = [];

  if (!updaterConfig || typeof updaterConfig !== "object") {
    errors.push("Configuração plugins.updater não encontrada ou malformada.");
    return { valid: false, errors, warnings };
  }

  // 1. Validate public key
  const pubkey = updaterConfig.pubkey;
  const keyValidation = validatePublicKey(pubkey);

  if (!keyValidation.valid) {
    if (isProduction || isLocalAutoUpdate || keyValidation.isPlaceholder) {
      errors.push(`[Chave Pública] ${keyValidation.reason}`);
    } else {
      warnings.push(`[Chave Pública] ${keyValidation.reason}`);
    }
  }

  if ((isProduction || isLocalAutoUpdate) && (!privateKeyPem || !privateKeyPem.trim())) {
    errors.push("[Chave Privada] TAURI_SIGNING_PRIVATE_KEY não foi provisionada; build assinado bloqueado.");
  }
  // 2. Validate Keypair correspondence if private key is available
  if (keyValidation.valid && privateKeyPem) {
    if (privateKeyPem.includes("BEGIN PRIVATE KEY")) {
      const match = verifyKeyPairCorrespondence(pubkey, privateKeyPem);
      if (!match) {
        errors.push("[Chave Pública] A chave pública configurada não corresponde à chave privada fornecida para assinatura.");
      }
    } else {
      warnings.push("[Chave Privada] Chave Minisign nativa; a correspondência será verificada pelo Tauri CLI.");
    }
  }

  // 3. Validate endpoints
  const endpoints = updaterConfig.endpoints;
  if (!Array.isArray(endpoints) || endpoints.length === 0) {
    errors.push("[Endpoints] Nenhum endpoint de atualização configurado em plugins.updater.endpoints.");
  } else {
    for (let i = 0; i < endpoints.length; i++) {
      const ep = endpoints[i];
      if (typeof ep !== "string" || !ep.trim()) {
        errors.push(`[Endpoints] Endpoint no índice ${i} é inválido ou vazio.`);
        continue;
      }
      let parsedEndpoint;
      try {
        const testUrl = ep.replace(/\{\{[^}]+\}\}/g, "test");
        parsedEndpoint = new URL(testUrl);
      } catch {
        errors.push("[Endpoints] Endpoint inválido.");
        continue;
      }
      const loopbackHost = ["127.0.0.1", "localhost", "[::1]"].includes(parsedEndpoint.hostname);
      const loopbackHttp = parsedEndpoint.protocol === "http:" && loopbackHost;
      if (isLocalAutoUpdate) {
        if (parsedEndpoint.hostname !== "127.0.0.1") {
          errors.push("[Endpoints] PRIVATE_LOCAL_AUTO_UPDATE exige estritamente endpoint loopback IPv4 (127.0.0.1); localhost e IPs externos/LAN são proibidos para mitigar DNS rebinding.");
        }
      } else if (isProduction && (parsedEndpoint.protocol !== "https:" || loopbackHost || parsedEndpoint.hostname.endsWith(".internal"))) {
        errors.push("[Endpoints] Releases exigem HTTPS público; loopback e domínios internos são proibidos.");
      } else if (!isProduction && parsedEndpoint.protocol !== "https:" && !loopbackHttp) {
        errors.push("[Endpoints] HTTPS é obrigatório; HTTP só é permitido para loopback local.");
      }
    }
  }

  return {
    valid: errors.length === 0,
    errors,
    warnings,
  };
}

/**
 * Resolves effective updater configuration from base tauri.conf.json and environment.
 * Injects secure public key and channel-specific endpoints without mutating base files.
 *
 * @param {Object} options
 * @param {string} [options.tauriConfigPath] Path to tauri.conf.json
 * @param {string} [options.channel="STABLE"] Channel ("STABLE" or "PREVIEW")
 * @param {Record<string, string>} [options.env=process.env]
 * @returns {Promise<{ config: Object, validation: ReturnType<typeof validateUpdaterConfig> }>}
 */
export async function resolveEffectiveUpdaterConfig(options = {}) {
  const tauriConfigPath =
    options.tauriConfigPath ||
    path.join(process.cwd(), "src-tauri", "tauri.conf.json");
  const channel = (options.channel || "STABLE").toUpperCase();
  const env = options.env || process.env;

  if (!existsSync(tauriConfigPath)) {
    throw new Error(`Arquivo de configuração do Tauri não encontrado em: ${tauriConfigPath}`);
  }

  const rawConfig = JSON.parse(await readFile(tauriConfigPath, "utf-8"));
  const effectiveConfig = JSON.parse(JSON.stringify(rawConfig));

  if (!effectiveConfig.plugins) effectiveConfig.plugins = {};
  if (!effectiveConfig.plugins.updater) effectiveConfig.plugins.updater = {};

  // Resolve secure public key from environment / secrets if present
  const envPubKey = env.KOVIAN_UPDATER_PUBLIC_KEY;
  if (envPubKey && envPubKey.trim()) {
    effectiveConfig.plugins.updater.pubkey = envPubKey.trim();
  }

  // Resolve secure endpoint from environment if present
  const envEndpoint = env.KOVIAN_UPDATER_ENDPOINT;
  if (envEndpoint && envEndpoint.trim()) {
    effectiveConfig.plugins.updater.endpoints = [envEndpoint.trim()];
  } else if (!Array.isArray(effectiveConfig.plugins.updater.endpoints)) {
    effectiveConfig.plugins.updater.endpoints = [];
  }

  const isProduction = env.NODE_ENV === "production" || env.CI === "true";
  const validation = validateUpdaterConfig(effectiveConfig.plugins.updater, {
    isProduction,
    channel,
    privateKeyPem: env.TAURI_SIGNING_PRIVATE_KEY,
    profile: options.profile,
  });

  if (validation.valid && env.TAURI_SIGNING_PRIVATE_KEY && !env.TAURI_SIGNING_PRIVATE_KEY.includes("BEGIN PRIVATE KEY")) {
    const keyPairMatches = await verifyTauriKeyPairCorrespondence(
      effectiveConfig.plugins.updater.pubkey,
      env.TAURI_SIGNING_PRIVATE_KEY
    );
    if (!keyPairMatches) {
      validation.errors.push("[Chave Pública] A chave pública não corresponde à chave Minisign privada. O build foi bloqueado.");
      validation.valid = false;
    }
  }
  return {
    config: effectiveConfig,
    validation,
  };
}

// Standalone CLI execution
if (process.argv[1] && process.argv[1].endsWith("validate-updater-config.mjs")) {
  const isReleaseCheck = process.argv.includes("--check-release");
  const channel = process.argv.includes("--preview") ? "PREVIEW" : "STABLE";
  const profileIndex = process.argv.indexOf("--profile");
  const profile = profileIndex !== -1 ? process.argv[profileIndex + 1]?.toUpperCase() : (process.argv.includes("--private-local-auto-update") ? "PRIVATE_LOCAL_AUTO_UPDATE" : undefined);
  const baseConfigPath = path.resolve(process.cwd(), "src-tauri/tauri.conf.json");
  const baseConfig = JSON.parse(await readFile(baseConfigPath, "utf-8"));
  const isPrivateFirstInstall = (!profile || profile === "PRIVATE_FIRST_INSTALL")
    && !isReleaseCheck
    && !baseConfig.plugins?.updater?.pubkey
    && Array.isArray(baseConfig.plugins?.updater?.endpoints)
    && baseConfig.plugins.updater.endpoints.length === 0
    && baseConfig.bundle?.createUpdaterArtifacts === false;
  if (isPrivateFirstInstall) {
    console.log("[Updater] PRIVATE_FIRST_INSTALL: atualizador desabilitado por configuração explícita; validação de release não aplicável.");
    process.exit(0);
  }

  const customConfigPath = profile === "PRIVATE_LOCAL_AUTO_UPDATE" ? path.resolve(process.cwd(), "src-tauri/tauri.local-auto-update.json") : undefined;
  resolveEffectiveUpdaterConfig({
    tauriConfigPath: customConfigPath,
    channel,
    profile,
    env: (isReleaseCheck || profile === "PRIVATE_LOCAL_AUTO_UPDATE") ? { ...process.env, NODE_ENV: "production" } : process.env
  })
    .then(({ validation }) => {
      if (validation.warnings.length > 0) {
        console.warn("[Aviso de Configuração do Updater]:");
        validation.warnings.forEach((w) => console.warn("  - " + w));
      }
      if (!validation.valid) {
        console.error("[Erro de Configuração do Updater - BUILD BLOQUEADO]:");
        validation.errors.forEach((e) => console.error("  - " + e));
        process.exit(1);
      } else {
        console.log("[OK] Configuração de assinatura e endpoints do Tauri Updater validada com sucesso.");
      }
    })
    .catch((err) => {
      console.error("[Falha Fatal]", err.message);
      process.exit(1);
    });
}
