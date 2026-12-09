#!/usr/bin/env node
import path from "node:path";
import { fileURLToPath } from "node:url";
import { MigrationManager, MIGRATION_APPROVAL_TOKEN } from "./migration-manager.mjs";

function readOption(name) {
  const index = process.argv.indexOf(name);
  return index >= 0 ? process.argv[index + 1] : undefined;
}
function required(name) {
  const value = readOption(name);
  if (!value) throw new Error("Parametro obrigatorio ausente: " + name);
  return value;
}

try {
  const mode = required("--mode");
  const databaseName = required("--database");
  const targetSchema = Number.parseInt(required("--target"), 10);
  const approvalToken = required("--approval");
  const migrationDir = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../apps/api/src/main/resources/db/migration");
  const manager = new MigrationManager({ migrationDir });
  let plan;
  if (mode === "INITIALIZE_EMPTY") {
    plan = await manager.validateFreshDatabaseAuthorization({
      targetSchema,
      databaseName,
      approvalToken,
      emptyDatabaseVerified: readOption("--empty-verified") === "true",
    });
  } else if (mode === "UPGRADE_EXISTING") {
    if (approvalToken !== MIGRATION_APPROVAL_TOKEN) throw new Error("Token de upgrade invalido.");
    plan = await manager.validateExecutionAuthorization({
      installedSchema: Number.parseInt(required("--installed-schema"), 10),
      targetSchema,
      databaseName,
      backupPath: required("--backup"),
      manifestPath: required("--manifest"),
      approvalToken,
    });
  } else {
    throw new Error("Modo invalido. Use INITIALIZE_EMPTY ou UPGRADE_EXISTING.");
  }
  process.stdout.write(JSON.stringify(plan, null, 2) + "\n");
  process.exitCode = 0;
} catch (error) {
  process.stderr.write((error instanceof Error ? error.message : String(error)) + "\n");
  process.exitCode = 1;
}