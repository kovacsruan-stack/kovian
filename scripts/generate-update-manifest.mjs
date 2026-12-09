#!/usr/bin/env node
/**
 * KOVIAN Auto Update Engine — Manifest Generation & Distribution Tool
 *
 * Conforms strictly to Tauri v2 Updater Specification:
 * https://v2.tauri.app/plugin/updater/
 *
 * Requirements:
 * 1. Strict Semantic Versioning (SemVer 2.0.0) validation and precedence comparison.
 * 2. Automated artifact discovery and platform/architecture validation.
 * 3. Minisign Ed25519 signature discovery and cryptographic payload verification.
 * 4. SHA-256 calculation.
 * 5. Coherence check (filename must match version and architecture).
 * 6. Channel allowlist (STABLE, PREVIEW, BETA).
 * 7. Generation of pub_date (ISO-8601) and notes.
 * 8. Rejection of unsigned packages (fail-closed).
 * 9. Anti-downgrade validation (targetVersion >= installedVersion).
 * 10. Strict HTTPS requirement for download URLs.
 * 11. Deterministic and safe writing of manifest to disk.
 */
import { readFile, writeFile, stat } from "node:fs/promises";
import { existsSync } from "node:fs";
import path from "node:path";
import crypto from "node:crypto";
import { verifyMinisignSignature } from "./tauri-signature-tool.mjs";

export const ALLOWED_CHANNELS = new Set(["STABLE", "PREVIEW", "BETA"]);

/**
 * Validates a version string against strict SemVer 2.0.0 rules.
 *
 * @param {string} version
 * @returns {{ valid: boolean, major?: number, minor?: number, patch?: number, prerelease?: string, tag?: string, buildMetadata?: string, reason?: string }}
 */
export function validateSemver(version) {
  if (!version || typeof version !== "string") {
    return { valid: false, reason: "A versão deve ser uma string não vazia." };
  }
  const trimmed = version.trim();
  // SemVer 2.0.0 official pattern with leading 'v' tolerance:
  // - Numeric identifiers in major, minor, patch and prerelease must NOT have leading zeros.
  // - Build metadata may be attached after '+'.
  const semverRegex = /^v?(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)(?:-((?:0|[1-9]\d*|\d*[a-zA-Z-][0-9a-zA-Z-]*)(?:\.(?:0|[1-9]\d*|\d*[a-zA-Z-][0-9a-zA-Z-]*))*))?(?:\+([0-9a-zA-Z-]+(?:\.[0-9a-zA-Z-]+)*))?$/;
  const match = semverRegex.exec(trimmed);
  if (!match) {
    return {
      valid: false,
      reason: `Versão '${version}' não segue o padrão estrito SemVer 2.0.0 (esperado: X.Y.Z, X.Y.Z-prerelease ou X.Y.Z-prerelease+build).`,
    };
  }
  return {
    valid: true,
    major: parseInt(match[1], 10),
    minor: parseInt(match[2], 10),
    patch: parseInt(match[3], 10),
    prerelease: match[4] || undefined,
    tag: match[4] || undefined,
    buildMetadata: match[5] || undefined,
  };
}

/**
 * Compares two SemVer 2.0.0 version strings following Section 11 precedence rules:
 * 1. Major, minor, and patch versions are compared numerically.
 * 2. Normal version has greater precedence than pre-release version.
 * 3. Identifiers in pre-release are compared left to right:
 *    - Numeric identifiers compared numerically.
 *    - Non-numeric compared lexically in ASCII sort order.
 *    - Numeric always has lower precedence than non-numeric.
 *    - Larger set of fields has higher precedence if preceding identifiers are equal.
 * 4. Build metadata is ignored in precedence comparison.
 *
 * @param {string} a Target version
 * @param {string} b Installed/Base version
 * @returns {number|null} 1 if a > b, 0 if equal, -1 if a < b, null if invalid
 */
export function compareSemver(a, b) {
  const parsedA = validateSemver(a);
  const parsedB = validateSemver(b);
  if (!parsedA.valid || !parsedB.valid) return null;

  if (parsedA.major !== parsedB.major) return parsedA.major > parsedB.major ? 1 : -1;
  if (parsedA.minor !== parsedB.minor) return parsedA.minor > parsedB.minor ? 1 : -1;
  if (parsedA.patch !== parsedB.patch) return parsedA.patch > parsedB.patch ? 1 : -1;

  // SemVer 2.0.0 rule: normal version > pre-release version
  if (!parsedA.prerelease && parsedB.prerelease) return 1;
  if (parsedA.prerelease && !parsedB.prerelease) return -1;
  if (!parsedA.prerelease && !parsedB.prerelease) return 0;

  // Compare pre-release dot-separated identifiers
  const partsA = parsedA.prerelease.split(".");
  const partsB = parsedB.prerelease.split(".");
  const maxLen = Math.max(partsA.length, partsB.length);

  for (let i = 0; i < maxLen; i++) {
    // Larger set of fields has higher precedence
    if (i >= partsA.length) return -1;
    if (i >= partsB.length) return 1;

    const idA = partsA[i];
    const idB = partsB[i];

    const isNumA = /^\d+$/.test(idA);
    const isNumB = /^\d+$/.test(idB);

    if (isNumA && isNumB) {
      const numA = Number(idA);
      const numB = Number(idB);
      if (numA !== numB) return numA > numB ? 1 : -1;
    } else if (isNumA && !isNumB) {
      // Numeric has lower precedence than non-numeric
      return -1;
    } else if (!isNumA && isNumB) {
      return 1;
    } else {
      // Lexical ASCII comparison
      if (idA !== idB) {
        return idA > idB ? 1 : -1;
      }
    }
  }

  return 0;
}

/**
 * Computes SHA-256 digest of a file.
 *
 * @param {string} filePath
 * @returns {Promise<string>} Hex digest
 */
export async function sha256File(filePath) {
  const data = await readFile(filePath);
  return crypto.createHash("sha256").update(data).digest("hex");
}

/**
 * Generates and validates a Tauri v2 update manifest.
 *
 * @param {Object} options
 * @param {string} options.version Target version (e.g. "1.1.0")
 * @param {string} [options.installedVersion] Current installed version to test anti-downgrade
 * @param {string} [options.previousVersion] Alias for installedVersion
 * @param {string} [options.channel="STABLE"] Channel ("STABLE", "PREVIEW", "BETA")
 * @param {string} [options.artifactPath] Local path to the Windows updater artifact
 * @param {string} [options.signaturePath] Local path to .sig signature file
 * @param {string} [options.signatureBase64] Direct signature string if file not used
 * @param {string} [options.publicKey] Minisign public key to cryptographically verify signature
 * @param {string} [options.downloadUrl] Target HTTPS download URL for the artifact
 * @param {string} [options.notes] Release notes
 * @param {string} [options.target="windows-x86_64"] Platform identifier
 * @param {string} [options.outputPath] Path to write the generated manifest JSON
 * @returns {Promise<Object>} The validated manifest object
 */
export async function generateUpdateManifest(options) {
  const {
    version,
    installedVersion,
    previousVersion,
    channel = "STABLE",
    artifactPath,
    signaturePath,
    signatureBase64,
    publicKey,
    downloadUrl,
    notes,
    target = "windows-x86_64",
    outputPath,
  } = options;

  // 1. Strict Semantic Version Validation
  const semverCheck = validateSemver(version);
  if (!semverCheck.valid) {
    throw new Error(`[KOVIAN Updater] Versão alvo inválida ('${version}'): ${semverCheck.reason}`);
  }

  // 2. Enforce Channel Allowlist
  const normalizedChannel = channel.trim().toUpperCase();
  if (!ALLOWED_CHANNELS.has(normalizedChannel)) {
    throw new Error(`[KOVIAN Updater] Canal inválido: '${channel}'. Canais permitidos: ${Array.from(ALLOWED_CHANNELS).join(", ")}.`);
  }

  // 3. Anti-downgrade verification if installedVersion or previousVersion is provided
  const baseVersion = installedVersion || previousVersion;
  if (baseVersion) {
    const cmp = compareSemver(version, baseVersion);
    if (cmp !== null && cmp < 0) {
      throw new Error(`[KOVIAN Updater] Downgrade bloqueado: a versão alvo (${version}) é inferior à instalada (${baseVersion}).`);
    }
  }

  // 4. Validate Artifact Existence and Filename Coherence
  let computedSha256 = "";
  let artifactBytes = null;
  if (artifactPath) {
    if (!existsSync(artifactPath)) {
      throw new Error(`[KOVIAN Updater] Artefato não encontrado em: '${artifactPath}'.`);
    }
    const artifactStat = await stat(artifactPath);
    if (artifactStat.size === 0) {
      throw new Error(`[KOVIAN Updater] O artefato '${artifactPath}' está vazio (0 bytes).`);
    }
    const fileName = path.basename(artifactPath);
    if (!fileName.includes(version)) {
      throw new Error(`[KOVIAN Updater] Incoerência detectada: o arquivo '${fileName}' não contém a versão alvo '${version}'.`);
    }
    artifactBytes = await readFile(artifactPath);
    computedSha256 = crypto.createHash("sha256").update(artifactBytes).digest("hex");
  }

  // 5. Locate and Validate Cryptographic Signature
  let resolvedSignature = "";
  const sigCandidate = signaturePath || (artifactPath ? `${artifactPath}.sig` : null);
  if (sigCandidate && existsSync(sigCandidate)) {
    resolvedSignature = (await readFile(sigCandidate, "utf-8")).trim();
  } else if (signaturePath && !existsSync(signaturePath)) {
    throw new Error(`[KOVIAN Updater] Arquivo de assinatura não encontrado em: '${signaturePath}'.`);
  } else if (signatureBase64) {
    resolvedSignature = signatureBase64.trim();
  }

  if (!resolvedSignature) {
    if (artifactPath && !existsSync(`${artifactPath}.sig`)) {
      throw new Error(`[KOVIAN Updater] Arquivo de assinatura não encontrado em: '${artifactPath}.sig'.`);
    }
    throw new Error("[KOVIAN Updater] Rejeição de segurança: o pacote não possui assinatura digital válida. Publicação abortada.");
  }

  // Cryptographic signature verification against artifact data
  const explicitPubKey = publicKey !== undefined ? publicKey : options.minisignPublicKey;
  const resolvedPubKey = explicitPubKey !== undefined ? explicitPubKey : process.env.KOVIAN_UPDATER_PUBLIC_KEY;
  if (!artifactBytes) {
    throw new Error("[KOVIAN Updater] Rejeição de segurança: o artefato local é obrigatório para verificar a assinatura antes da publicação.");
  }
  if (!resolvedPubKey || !String(resolvedPubKey).trim()) {
    throw new Error("[KOVIAN Updater] Rejeição de segurança: Chave pública Minisign obrigatória não configurada. Nenhum manifesto será publicado sem verificação criptográfica.");
  }
  const verified = verifyMinisignSignature(artifactBytes, resolvedSignature, resolvedPubKey);
  if (!verified) {
    throw new Error("[KOVIAN Updater] Rejeição de segurança: a assinatura digital Minisign Ed25519 não confere com os bytes do artefato distribuído.");
  }

  // 6. Target Architecture Validation
  if (artifactPath && target === "windows-x86_64") {
    const fileName = path.basename(artifactPath).toLowerCase();
    if (fileName.includes("arm64") || fileName.includes("ia32") || fileName.includes("x86_32")) {
      throw new Error(`[KOVIAN Updater] Incoerência de arquitetura: artefato '${fileName}' não é compatível com o target '${target}'.`);
    }
  }

  // 6. Enforce HTTPS URL Policy
  if (typeof downloadUrl !== "string" || !downloadUrl.trim()) {
    throw new Error("[KOVIAN Updater] URL HTTPS explícita do artefato é obrigatória; endpoints fictícios ou implícitos não são permitidos.");
  }
  let parsedDownloadUrl;
  try {
    parsedDownloadUrl = new URL(downloadUrl);
  } catch {
    throw new Error("[KOVIAN Updater] URL de download inválida.");
  }
  if (
    parsedDownloadUrl.protocol !== "https:"
    || !parsedDownloadUrl.hostname
    || parsedDownloadUrl.username
    || parsedDownloadUrl.password
    || parsedDownloadUrl.hash
  ) {
    throw new Error("[KOVIAN Updater] Violação de transporte: URL do artefato deve ser HTTPS válida, sem credenciais ou fragmento.");
  }
  const effectiveUrl = parsedDownloadUrl.toString();

  // 7. Build Canonical Tauri v2 Manifest
  const manifest = {
    version: version.startsWith("v") ? version.slice(1) : version,
    channel: normalizedChannel,
    notes: notes || `KOVIAN Desktop Release v${version} (${normalizedChannel})`,
    pub_date: new Date().toISOString(),
    platforms: {
      [target]: {
        signature: resolvedSignature,
        url: effectiveUrl,
        sha256: computedSha256 || undefined,
      },
    },
  };

  // Safe and deterministic write of manifest to disk
  if (outputPath) {
    await writeFile(outputPath, JSON.stringify(manifest, null, 2), "utf-8");
  }

  return manifest;
}

// Standalone CLI runner
if (process.argv[1] && process.argv[1].endsWith("generate-update-manifest.mjs")) {
  const args = process.argv.slice(2);
  const version = args[0] || "1.0.0";
  const channel = args[1] || "STABLE";
  const artifactPath = args[2] || null;
  const outputPath = args[3] || "latest.json";

  generateUpdateManifest({ version, channel, artifactPath, outputPath })
    .then((m) => {
      console.log(`[OK] Manifesto gerado com sucesso em: ${outputPath}`);
      console.log(JSON.stringify(m, null, 2));
    })
    .catch((err) => {
      console.error("[Erro]", err.message);
      process.exit(1);
    });
}
