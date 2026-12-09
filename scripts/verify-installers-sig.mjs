import fs from "node:fs";
import path from "node:path";
import { verifyMinisignSignature } from "./tauri-signature-tool.mjs";

function optionValue(name) {
  const index = process.argv.indexOf(name);
  return index >= 0 ? process.argv[index + 1] : undefined;
}

function optionValues(name) {
  const values = [];
  for (let index = 0; index < process.argv.length; index += 1) {
    if (process.argv[index] === name && process.argv[index + 1]) {
      values.push(process.argv[index + 1]);
    }
  }
  return values;
}

const packageJson = JSON.parse(fs.readFileSync(path.join(process.cwd(), "package.json"), "utf8"));
const version = optionValue("--version") ?? packageJson.version;
const bundleType = (optionValue("--bundle-type") ?? "ALL").toUpperCase();

if (!/^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)(?:-[0-9A-Za-z.-]+)?$/.test(version)) {
  throw new Error("Invalid release version supplied to installer signature verifier.");
}
if (!["NSIS", "MSI", "ALL"].includes(bundleType)) {
  throw new Error("Unsupported bundle type. Expected NSIS, MSI or ALL.");
}

const localAppData = process.env.LOCALAPPDATA;
const publicKeyPath = localAppData
  ? path.join(localAppData, "KOVIAN", "secrets", "tauri-updater.private.key.pub")
  : null;
const publicKey = (process.env.KOVIAN_UPDATER_PUBLIC_KEY
  || (publicKeyPath && fs.existsSync(publicKeyPath) ? fs.readFileSync(publicKeyPath, "utf8") : "")
).trim();

if (!publicKey) {
  throw new Error("Minisign public key is not provisioned for this Windows build.");
}

const artifactsDir = path.join(process.cwd(), "artifacts", "installers");
const requiredInstallers = [];
if (bundleType === "NSIS" || bundleType === "ALL") {
  requiredInstallers.push("KOVIAN_" + version + "_x64-setup.exe");
}
if (bundleType === "MSI" || bundleType === "ALL") {
  requiredInstallers.push("KOVIAN_" + version + "_x64_en-US.msi");
}

const explicitUpdaterFiles = optionValues("--updater-file");
const updaterFiles = explicitUpdaterFiles.length > 0
  ? explicitUpdaterFiles
  : fs.readdirSync(artifactsDir).filter((name) =>
      name.startsWith("KOVIAN_" + version + "_") && name.endsWith(".zip")
    );

if (updaterFiles.length === 0) {
  throw new Error("No version-matched Tauri updater ZIP was supplied or found.");
}

const artifactNames = [...requiredInstallers, ...updaterFiles];
const uniqueArtifactNames = [...new Set(artifactNames)];
let verifiedCount = 0;

for (const name of uniqueArtifactNames) {
  if (path.basename(name) !== name || !name.startsWith("KOVIAN_" + version + "_")) {
    throw new Error("Unsafe or version-mismatched artifact name: " + name);
  }

  const artifactPath = path.join(artifactsDir, name);
  const signaturePath = artifactPath + ".sig";
  if (!fs.existsSync(artifactPath)) {
    throw new Error("Required release artifact is missing: " + artifactPath);
  }
  if (!fs.existsSync(signaturePath)) {
    throw new Error("Minisign signature is missing: " + signaturePath);
  }

  const artifact = fs.readFileSync(artifactPath);
  const signatureText = fs.readFileSync(signaturePath, "utf8").trim();
  if (!artifact.length || !verifyMinisignSignature(artifact, signatureText, publicKey)) {
    throw new Error("Minisign verification failed for " + name);
  }

  const decodedEnvelope = Buffer.from(signatureText, "base64").toString("utf8");
  const trustedComment = decodedEnvelope
    .split(/\r?\n/)
    .find((line) => line.startsWith("trusted comment:")) ?? "";
  if (!trustedComment.includes("version:" + version)) {
    throw new Error("Signature for " + name + " is not cryptographically bound to version " + version + ".");
  }

  verifiedCount += 1;
  console.log("[VERIFIED] " + name + " | version-bound Minisign signature valid");
}

console.log("SUCCESS: " + verifiedCount + " version-bound release artifact signature(s) verified.");