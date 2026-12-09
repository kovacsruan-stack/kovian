#!/usr/bin/env node
/**
 * KOVIAN Tauri Build Configuration Script
 *
 * Configures Tauri 2 build profile deterministically:
 * - PRIVATE_FIRST_INSTALL: Disables auto-updater, eliminates placeholder keys and fictitious endpoints,
 *   disables updater artifact packaging (createUpdaterArtifacts = false), and bundles backend JAR.
 * - AUTO_UPDATE: Validates real cryptographic keys and HTTPS distribution endpoints before enabling
 *   updater artifact generation.
 */

import { readFile, writeFile } from "node:fs/promises";
import { existsSync } from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { validatePublicKey, verifyTauriKeyPairCorrespondence, PLACEHOLDER_KEY_MARKERS } from "./validate-updater-config.mjs";

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT_DIR = path.resolve(__dirname, "..");
const TAURI_CONF_PATH = path.join(ROOT_DIR, "src-tauri", "tauri.conf.json");

export const PROFILES = {
  PRIVATE_FIRST_INSTALL: "PRIVATE_FIRST_INSTALL",
  AUTO_UPDATE: "AUTO_UPDATE",
  PRIVATE_LOCAL_AUTO_UPDATE: "PRIVATE_LOCAL_AUTO_UPDATE",
};

/**
 * Builds deterministic Tauri configuration for the selected profile.
 *
 * @param {Object} options
 * @param {string} [options.profile="PRIVATE_FIRST_INSTALL"]
 * @param {string} [options.channel="STABLE"]
 * @param {Record<string, string>} [options.env=process.env]
 * @param {string} [options.baseConfigPath]
 * @param {string} [options.outputPath]
 * @returns {Promise<{ profile: string, config: Object, configPath: string, updaterActive: boolean }>}
 */
export async function configureTauriBuild(options = {}) {
  const profile = (options.profile || process.env.KOVIAN_BUILD_PROFILE || PROFILES.PRIVATE_FIRST_INSTALL).toUpperCase();
  const channel = (options.channel || process.env.KOVIAN_UPDATER_CHANNEL || (profile === PROFILES.PRIVATE_LOCAL_AUTO_UPDATE ? "BETA" : "STABLE")).toUpperCase();
  const env = options.env || process.env;
  const baseConfigPath = options.baseConfigPath || TAURI_CONF_PATH;

  if (!existsSync(baseConfigPath)) {
    throw new Error(`Arquivo base tauri.conf.json não encontrado em: ${baseConfigPath}`);
  }

  const baseConfig = JSON.parse(await readFile(baseConfigPath, "utf-8"));
  const config = JSON.parse(JSON.stringify(baseConfig));

  if (!config.bundle) config.bundle = {};
  if (!config.plugins) config.plugins = {};

  // Bundle exactly one authoritative backend JAR. Including both the Maven
  // target and private-install copy creates duplicate destination names and
  // can package stale bytes depending on Tauri resource ordering.
  const backendJarResource = "../artifacts/private-install/kovian-api-0.1.0-SNAPSHOT.jar";
  const sourceJarResource = "../apps/api/target/kovian-api-0.1.0-SNAPSHOT.jar";
  const resources = Array.isArray(config.bundle.resources) ? config.bundle.resources : [];
  config.bundle.resources = resources.filter((resource) => resource !== sourceJarResource);
  if (!config.bundle.resources.includes(backendJarResource)) {
    config.bundle.resources.push(backendJarResource);
  }

  // Ensure autonomous Java runtime (jlink) is bundled when present
  const javaRuntimePath = path.join(ROOT_DIR, "artifacts", "private-install", "runtime", "java-runtime");
  const javaRuntimeResource = "../artifacts/private-install/runtime/java-runtime/**/*";
  if (existsSync(javaRuntimePath) && !config.bundle.resources.includes(javaRuntimeResource)) {
    config.bundle.resources.push(javaRuntimeResource);
  }

  let updaterActive = false;
  let outputPath = options.outputPath;

  if (profile === PROFILES.PRIVATE_FIRST_INSTALL) {
    // 1. Private First Install Profile: Auto-updater strictly disabled
    config.bundle.createUpdaterArtifacts = false;
    config.plugins.updater = {
      endpoints: [],
      pubkey: "",
    };

    if (!outputPath) {
      outputPath = path.join(ROOT_DIR, "src-tauri", "tauri.private-first-install.json");
    }

    updaterActive = false;
  } else if (profile === PROFILES.AUTO_UPDATE) {
    // 2. Production Auto-Update Release Profile: Cryptographic validation strictly enforced
    const pubkey = env.KOVIAN_UPDATER_PUBLIC_KEY || config.plugins.updater?.pubkey;
    const keyValidation = validatePublicKey(pubkey);

    if (!keyValidation.valid) {
      throw new Error(
        `[KOVIAN BUILD - AUTO_UPDATE] Chave pública inválida ou não provisionada para release: ${keyValidation.reason}`
      );
    }

    const endpoint = env.KOVIAN_UPDATER_ENDPOINT || config.plugins.updater?.endpoints?.[0];
    let parsedEndpoint;
    try {
      parsedEndpoint = new URL(endpoint);
    } catch {
      throw new Error("[KOVIAN BUILD - AUTO_UPDATE] Endpoint de atualização não configurado ou inválido.");
    }
    const loopbackHost = ["127.0.0.1", "localhost", "[::1]"].includes(parsedEndpoint.hostname);
    if (parsedEndpoint.protocol !== "https:" || loopbackHost || parsedEndpoint.hostname.endsWith(".internal")) {
      throw new Error("[KOVIAN BUILD - AUTO_UPDATE] Endpoint HTTPS público obrigatório; loopback e domínios internos não são permitidos em releases.");
    }

    for (const marker of PLACEHOLDER_KEY_MARKERS) {
      if (endpoint.includes(marker) || parsedEndpoint.hostname.endsWith(".internal")) {
        throw new Error(
          `[KOVIAN BUILD - AUTO_UPDATE] Endpoint contém marcador ou domínio proibido: '${marker}'.`
        );
      }
    }

    const privateKeyPem = env.TAURI_SIGNING_PRIVATE_KEY;
    if (!privateKeyPem || !privateKeyPem.trim()) {
      throw new Error(
        "[KOVIAN BUILD - AUTO_UPDATE] TAURI_SIGNING_PRIVATE_KEY não foi provisionada no ambiente de build."
      );
    }
    if (!(await verifyTauriKeyPairCorrespondence(pubkey, privateKeyPem))) {
      throw new Error(
        "[KOVIAN BUILD - AUTO_UPDATE] A chave pública Minisign não corresponde à chave privada de assinatura."
      );
    }
    config.bundle.createUpdaterArtifacts = true;
    config.plugins.updater = {
      endpoints: [endpoint],
      pubkey: pubkey.trim(),
      requireSignedVersion: true,
      allowDowngrades: false,
    };

    if (!outputPath) {
      outputPath = path.join(ROOT_DIR, "src-tauri", "tauri.auto-update.json");
    }

    updaterActive = true;
  } else if (profile === PROFILES.PRIVATE_LOCAL_AUTO_UPDATE) {
    // 3. Private Local Auto-Update Profile (Studio RK):
    // Cryptographic validation strictly enforced using loopback Spring Boot endpoint and local Minisign key
    let pubkey = env.KOVIAN_UPDATER_PUBLIC_KEY;
    if (!pubkey) {
      const localAppData = process.env.LOCALAPPDATA || (process.env.USERPROFILE ? path.join(process.env.USERPROFILE, "AppData", "Local") : "");
      const secretPubPath = localAppData ? path.join(localAppData, "KOVIAN", "secrets", "tauri-updater.private.key.pub") : null;
      if (secretPubPath && existsSync(secretPubPath)) {
        pubkey = (await readFile(secretPubPath, "utf-8")).trim();
      }
    }
    if (!pubkey) {
      pubkey = config.plugins.updater?.pubkey;
    }

    const keyValidation = validatePublicKey(pubkey);
    if (!keyValidation.valid) {
      throw new Error(
        `[KOVIAN BUILD - PRIVATE_LOCAL_AUTO_UPDATE] Chave pública inválida ou não provisionada: ${keyValidation.reason}`
      );
    }

    if (!["BETA", "STABLE"].includes(channel)) { throw new Error("PRIVATE_LOCAL_AUTO_UPDATE supports only BETA or STABLE channels."); }
    const defaultLoopbackEndpoint = "http://127.0.0.1:18741/api/updates/tauri/{{target}}/{{current_version}}/latest.json?channel=" + channel.toLowerCase();
    const endpoint = env.KOVIAN_UPDATER_ENDPOINT || defaultLoopbackEndpoint;
        let parsedEndpoint;
    try {
      const testUrl = endpoint.replace(/\{\{[^}]+\}\}/g, "test");
      parsedEndpoint = new URL(testUrl);
    } catch {
      throw new Error("[KOVIAN BUILD - PRIVATE_LOCAL_AUTO_UPDATE] Endpoint de atualização não configurado ou inválido.");
    }

    const isLoopback = parsedEndpoint.hostname === "127.0.0.1";
    if (!isLoopback) {
      throw new Error(
        `[KOVIAN BUILD - PRIVATE_LOCAL_AUTO_UPDATE] O endpoint local deve utilizar estritamente loopback IPv4 (127.0.0.1). Endpoint '${parsedEndpoint.hostname}' rejeitado.`
      );
    }

    if (!endpoint.includes("/{{target}}/{{current_version}}/latest.json") || !endpoint.toLowerCase().includes("channel=" + channel.toLowerCase())) {
      throw new Error(
        "[KOVIAN BUILD - PRIVATE_LOCAL_AUTO_UPDATE] Endpoint deve incluir {{target}}, {{current_version}} e o canal de release na rota latest.json."
      );
    }

    const privateKeyPem = env.TAURI_SIGNING_PRIVATE_KEY;
    if (!privateKeyPem || !privateKeyPem.trim()) {
      throw new Error(
        "[KOVIAN BUILD - PRIVATE_LOCAL_AUTO_UPDATE] TAURI_SIGNING_PRIVATE_KEY não foi provisionada no ambiente de build. É estritamente obrigatória para gerar pacotes assinados."
      );
    }
    if (!(await verifyTauriKeyPairCorrespondence(pubkey, privateKeyPem))) {
      throw new Error(
        "[KOVIAN BUILD - PRIVATE_LOCAL_AUTO_UPDATE] A chave pública Minisign não corresponde à chave privada de assinatura."
      );
    }

    config.bundle.createUpdaterArtifacts = true;
    config.plugins.updater = {
      endpoints: [endpoint],
      pubkey: pubkey.trim(),
      requireSignedVersion: true,
      allowDowngrades: false,
      dangerousInsecureTransportProtocol: true,
    };

    if (!outputPath) {
      outputPath = path.join(ROOT_DIR, "src-tauri", "tauri.local-auto-update.json");
    }

    updaterActive = true;
  } else {
    throw new Error(`Perfil de compilação desconhecido: '${profile}'. Use 'PRIVATE_FIRST_INSTALL', 'AUTO_UPDATE' ou 'PRIVATE_LOCAL_AUTO_UPDATE'.`);
  }

  // Write the deterministic profile configuration
  await writeFile(outputPath, JSON.stringify(config, null, 2) + "\n", "utf-8");

  return {
    profile,
    config,
    configPath: outputPath,
    updaterActive,
  };
}

// Standalone CLI execution
if (process.argv[1] && process.argv[1].endsWith("configure-tauri-build.mjs")) {
  let profile = PROFILES.PRIVATE_FIRST_INSTALL;
  let channel = "STABLE";

  for (let i = 2; i < process.argv.length; i++) {
    if (process.argv[i] === "--profile" && process.argv[i + 1]) {
      profile = process.argv[++i].toUpperCase();
    } else if (process.argv[i] === "--channel" && process.argv[i + 1]) {
      channel = process.argv[++i].toUpperCase();
    } else if (process.argv[i] === "--auto-update") {
      profile = PROFILES.AUTO_UPDATE;
    } else if (process.argv[i] === "--private-first-install") {
      profile = PROFILES.PRIVATE_FIRST_INSTALL;
    } else if (process.argv[i] === "--private-local-auto-update") {
      profile = PROFILES.PRIVATE_LOCAL_AUTO_UPDATE;
    }
  }

  configureTauriBuild({ profile, channel })
    .then((res) => {
      console.log(`[KOVIAN BUILD] Perfil configurado: ${res.profile}`);
      console.log(`[KOVIAN BUILD] Arquivo gerado: ${res.configPath}`);
      console.log(`[KOVIAN BUILD] Atualizador ativo: ${res.updaterActive ? "SIM" : "NÃO (desabilitado com segurança)"}`);
      console.log(`[KOVIAN BUILD] Empacotamento de artefatos de update: ${res.config.bundle?.createUpdaterArtifacts ? "ATIVO" : "DESATIVADO"}`);
      console.log(`[KOVIAN BUILD] Recursos empacotados: ${JSON.stringify(res.config.bundle?.resources)}`);
    })
    .catch((err) => {
      console.error("[KOVIAN BUILD - ERRO FATAL]:", err.message);
      process.exit(1);
    });
}
