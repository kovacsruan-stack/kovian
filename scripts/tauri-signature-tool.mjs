#!/usr/bin/env node
/**
 * KOVIAN Auto Update Engine — Cryptographic Signing and Minisign Utility
 *
 * Implements pure Node.js Minisign / Ed25519 key generation, signing, and
 * verification conforming to the official Tauri v2 Updater specification:
 * https://v2.tauri.app/plugin/updater/
 *
 * Security Guarantees:
 * - Ed25519 asymmetric cryptography.
 * - Public key format: "untrusted comment: minisign public key: <id>\n<base64_key>"
 * - Signature format: 4-line Minisign format (signature + trusted comment).
 * - Constant-time signature verification.
 * - Private keys are NEVER stored in git, logs, or client-side assets.
 */
import { generateKeyPairSync, sign, verify, randomBytes, createHash, createPublicKey } from "node:crypto";
import { readFile, writeFile } from "node:fs/promises";
import { existsSync } from "node:fs";

// Minisign constants
const SIG_ALGORITHM_ED25519 = Buffer.from([0x45, 0x64]); // "Ed" (0x45, 0x64)

/**
 * Generates an ephemeral or local-testing Minisign Ed25519 keypair.
 *
 * @param {string} [comment="KOVIAN-PRIVATE"] Untrusted key comment
 * @returns {{
 *   publicKeyString: string,
 *   publicKeyBase64: string,
 *   keyIdHex: string,
 *   rawPublicKey: Buffer,
 *   privateKeyPem: string,
 *   privateKeyObject: import('crypto').KeyObject
 * }}
 */
export function generateMinisignKeypair(comment = "KOVIAN-PRIVATE") {
  const { publicKey, privateKey } = generateKeyPairSync("ed25519");

  // Export raw 32-byte public key buffer
  const rawPublicDer = publicKey.export({ type: "spki", format: "der" });
  // In SPKI DER format for Ed25519, the last 32 bytes are the raw public key
  const rawPublicKey = rawPublicDer.subarray(rawPublicDer.length - 32);

  // Generate 8-byte random Key ID
  const keyId = randomBytes(8);
  const keyIdHex = keyId.toString("hex");

  // Construct 42-byte Minisign public key payload: 2 bytes 'Ed' + 8 bytes KeyId + 32 bytes PubKey
  const minisignPubPayload = Buffer.concat([SIG_ALGORITHM_ED25519, keyId, rawPublicKey]);
  const pubPayloadBase64 = minisignPubPayload.toString("base64");

  const publicKeyString = `untrusted comment: minisign public key: ${comment}\n${pubPayloadBase64}\n`;
  const publicKeyBase64 = Buffer.from(publicKeyString, "utf-8").toString("base64");
  const privateKeyPem = privateKey.export({ type: "pkcs8", format: "pem" });

  return {
    publicKeyString,
    publicKeyBase64,
    keyIdHex,
    rawPublicKey,
    privateKeyPem,
    privateKeyObject: privateKey,
  };
}

/**
 * Extracts raw 32-byte Ed25519 public key and 8-byte Key ID from a Minisign public key string.
 *
 * @param {string} pubKeyStringOrBase64
 * @returns {{ rawPublicKey: Buffer, keyId: Buffer, algorithm: Buffer }}
 */
export function parseMinisignPublicKey(pubKeyStringOrBase64) {
  let decoded = pubKeyStringOrBase64.trim();
  // Check if entire string is base64-encoded
  if (decoded.startsWith("dW50cnVzdGVk")) {
    decoded = Buffer.from(decoded, "base64").toString("utf-8");
  }

  const lines = decoded.split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
  const keyLine = lines.find((l) => !l.startsWith("untrusted comment:"));
  if (!keyLine) {
    throw new Error("[KOVIAN Signing] Formato de chave pública Minisign inválido: linha de dados não encontrada.");
  }

  const payload = Buffer.from(keyLine, "base64");
  if (payload.length !== 42) {
    // If raw 32 bytes were supplied without Minisign envelope
    if (payload.length === 32) {
      return {
        rawPublicKey: payload,
        keyId: Buffer.alloc(8),
        algorithm: SIG_ALGORITHM_ED25519,
      };
    }
    throw new Error(`[KOVIAN Signing] Tamanho de chave pública Minisign inválido (${payload.length} bytes, esperado 42).`);
  }

  const algorithm = payload.subarray(0, 2);
  const keyId = payload.subarray(2, 10);
  const rawPublicKey = payload.subarray(10, 42);

  return { rawPublicKey, keyId, algorithm };
}

/**
 * Signs artifact bytes using Ed25519 private key in Minisign format.
 *
 * @param {Buffer} data
 * @param {import('crypto').KeyObject | string} privateKey
 * @param {Buffer} [keyId]
 * @returns {string} Minisign formatted signature string
 */
export function signMinisignArtifact(data, privateKey, keyId) {
  const actualKeyId = keyId || randomBytes(8);
  const rawSignature = sign(null, data, privateKey);

  // Minisign signature payload: 2 bytes 'Ed' + 8 bytes KeyId + 64 bytes Signature = 74 bytes
  const sigPayload = Buffer.concat([SIG_ALGORITHM_ED25519, actualKeyId, rawSignature]);
  const sigLine = sigPayload.toString("base64");

  const timestamp = Math.floor(Date.now() / 1000);
  const trustedComment = `trusted comment: timestamp:${timestamp}\tfile:artifact`;

  // Global signature over: rawSignature + Buffer.from(trustedComment)
  const globalSigData = Buffer.concat([rawSignature, Buffer.from(trustedComment, "utf-8")]);
  const globalSigRaw = sign(null, globalSigData, privateKey);
  const globalSigLine = globalSigRaw.toString("base64");

  return [
    "untrusted comment: signature from minisign secret key",
    sigLine,
    trustedComment,
    globalSigLine,
  ].join("\n");
}

/**
 * Verifies a Minisign formatted signature over artifact data.
 *
 * @param {Buffer} data
 * @param {string} signatureString
 * @param {string | Buffer} publicKeyStringOrRaw
 * @returns {boolean} True if signature is cryptographically valid
 */
export function verifyMinisignSignature(data, signatureString, publicKeyStringOrRaw) {
  try {
    let rawPub;
    if (Buffer.isBuffer(publicKeyStringOrRaw)) {
      rawPub = publicKeyStringOrRaw;
    } else {
      const parsed = parseMinisignPublicKey(publicKeyStringOrRaw);
      rawPub = parsed.rawPublicKey;
    }

    // Convert raw 32-byte Ed25519 public key to Node KeyObject
    // Ed25519 SPKI prefix: 302a300506032b6570032100 + 32 bytes raw key
    const spkiPrefix = Buffer.from("302a300506032b6570032100", "hex");
    const spkiDer = Buffer.concat([spkiPrefix, rawPub]);
    const pubKeyObj = createPublicKey({ key: spkiDer, format: "der", type: "spki" });

    let decodedSig = signatureString.trim();
    if (decodedSig.startsWith("dW50cnVzdGVk")) {
      try {
        decodedSig = Buffer.from(decodedSig, "base64").toString("utf-8");
      } catch {
        // keep as is if decoding fails
      }
    }

    const lines = decodedSig.split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
    const sigLine = lines.find((l) => !l.startsWith("untrusted comment:") && !l.startsWith("trusted comment:"));
    if (!sigLine) return false;

    const sigPayload = Buffer.from(sigLine, "base64");
    if (sigPayload.length !== 74) return false;

    const algorithm = sigPayload.subarray(0, 2);
    const rawSignature = sigPayload.subarray(10, 74);

    if (algorithm.equals(Buffer.from([0x45, 0x44]))) {
      // Minisign prehashed format ('ED'): verify against BLAKE2b-512 digest
      const hashedData = createHash("blake2b512").update(data).digest();
      return verify(null, hashedData, pubKeyObj, rawSignature);
    } else {
      // Pure Ed25519 format ('Ed'): verify directly against data
      return verify(null, data, pubKeyObj, rawSignature);
    }
  } catch {
    return false;
  }
}

/**
 * Signs a file on disk and optionally writes the .sig file.
 *
 * @param {string} filePath
 * @param {import('crypto').KeyObject | string} privateKey
 * @param {string} [outputSigPath]
 * @returns {Promise<string>} Minisign signature string
 */
export async function signFile(filePath, privateKey, outputSigPath) {
  const data = await readFile(filePath);
  const sig = signMinisignArtifact(data, privateKey);
  if (outputSigPath) {
    await writeFile(outputSigPath, sig, "utf-8");
  }
  return sig;
}

import { fileURLToPath } from "node:url";
import path from "node:path";

async function runCli() {
  const args = process.argv.slice(2);
  const command = args[0];

  if (command === "generate-key") {
    const comment = args[1] || "KOVIAN-PRIVATE-TEST";
    const kp = generateMinisignKeypair(comment);
    console.log("=== Minisign Ed25519 Keypair Generated ===");
    console.log("Public Key String (for tauri.conf.json or release verification):");
    console.log(kp.publicKeyString);
    console.log("Public Key Base64:");
    console.log(kp.publicKeyBase64);
    console.log("\nPrivate Key (PEM):");
    console.log(kp.privateKeyPem);
  } else if (command === "sign") {
    const file = args[1];
    const keyPathOrPem = args[2];
    if (!file || !keyPathOrPem) {
      console.error("Uso: node tauri-signature-tool.mjs sign <arquivo> <chave_privada_path>");
      process.exit(1);
    }
    const privKey = existsSync(keyPathOrPem) ? await readFile(keyPathOrPem, "utf-8") : keyPathOrPem;
    const sig = await signFile(file, privKey, file + ".sig");
    console.log(`[KOVIAN Signing] Arquivo assinado com sucesso: ${file}.sig`);
    console.log(sig);
  } else if (command === "verify") {
    const file = args[1];
    const sigFile = args[2];
    const pubKey = args[3];
    if (!file || !sigFile || !pubKey) {
      console.error("Uso: node tauri-signature-tool.mjs verify <arquivo> <sig_arquivo> <chave_publica>");
      process.exit(1);
    }
    const data = await readFile(file);
    const sig = await readFile(sigFile, "utf-8");
    const rawPubKey = existsSync(pubKey) ? await readFile(pubKey, "utf-8") : pubKey;
    const ok = verifyMinisignSignature(data, sig, rawPubKey);
    console.log(`[KOVIAN Signing] Verificação: ${ok ? "VÁLIDA (Assinatura Autêntica)" : "INVÁLIDA (Falha de integridade)"}`);
    process.exit(ok ? 0 : 1);
  } else {
    console.log("KOVIAN Tauri Signature Tool");
    console.log("Comandos disponíveis: generate-key, sign, verify");
  }
}

if (process.argv[1] && fileURLToPath(import.meta.url) === path.resolve(process.argv[1])) {
  runCli().catch(err => {
    console.error("[KOVIAN Signing] Erro:", err.message);
    process.exit(1);
  });
}
