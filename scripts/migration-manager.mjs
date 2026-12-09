#!/usr/bin/env node
import { promises as fs } from "node:fs";
import path from "node:path";
import crypto from "node:crypto";

export const APPROVED_SCHEMA_VERSION = 41;
export const MIGRATION_APPROVAL_TOKEN = "APPLY_SCHEMA_V41";
export const FRESH_DATABASE_APPROVAL_TOKEN = "INITIALIZE_EMPTY_DATABASE_V41";
const MAX_BACKUP_AGE_MS = 24 * 60 * 60 * 1000;

export class MigrationManager {
  constructor(options = {}) {
    this.migrationDir = options.migrationDir || path.resolve(process.cwd(), "apps/api/src/main/resources/db/migration");
    this.approvedSchemaVersion = options.approvedSchemaVersion ?? APPROVED_SCHEMA_VERSION;
  }

  async scanMigrationFiles() {
    const entries = await fs.readdir(this.migrationDir, { withFileTypes: true });
    const migrations = [];
    for (const entry of entries) {
      if (!entry.isFile() || !/^V\d+__.+\.sql$/.test(entry.name)) continue;
      const [, versionText, description] = /^V(\d+)__(.+)\.sql$/.exec(entry.name);
      const content = await fs.readFile(path.join(this.migrationDir, entry.name), "utf8");
      if (!content.trim()) throw new Error("Migration vazia: " + entry.name);
      migrations.push({
        file: entry.name,
        version: Number.parseInt(versionText, 10),
        description: description.replace(/_/g, " "),
        sha256: crypto.createHash("sha256").update(content).digest("hex"),
        // Any DROP/TRUNCATE is blocked, including IF EXISTS. Review must be explicit.
        isDestructive: /\b(DROP\s+(?:TABLE|COLUMN|SCHEMA|TYPE|SEQUENCE)|TRUNCATE)\b/i.test(content),
        lineCount: content.split(/\r?\n/).length,
      });
    }
    migrations.sort((a, b) => a.version - b.version);
    for (let index = 1; index < migrations.length; index += 1) {
      if (migrations[index - 1].version === migrations[index].version) {
        throw new Error("Versoes de migration duplicadas: " + migrations[index].version);
      }
    }
    return migrations;
  }

  evaluateCompatibility(installedSchema, targetSchema, migrations) {
    if (!Number.isInteger(installedSchema) || installedSchema < 0 ||
        !Number.isInteger(targetSchema) || targetSchema < 1) {
      return { compatible: false, reason: "Versoes de schema invalidas.", pendingCount: 0, pending: [] };
    }
    if (targetSchema > this.approvedSchemaVersion) {
      return { compatible: false, reason: "Schema V" + targetSchema + " excede o limite aprovado V" + this.approvedSchemaVersion + ".", pendingCount: 0, pending: [] };
    }
    if (installedSchema > targetSchema) {
      return { compatible: false, reason: "Downgrade bloqueado: Schema atual V" + installedSchema + " e superior a V" + targetSchema + ".", pendingCount: 0, pending: [] };
    }
    if (installedSchema === targetSchema) {
      return { compatible: false, reason: "Schema ja esta na versao alvo; nenhuma migration pendente.", pendingCount: 0, pending: [] };
    }
    const pending = migrations.filter((migration) =>
      migration.version > installedSchema && migration.version <= targetSchema &&
      migration.version <= this.approvedSchemaVersion
    );
    const expected = Array.from({ length: targetSchema - installedSchema }, (_, index) => installedSchema + index + 1);
    const found = new Set(pending.map((migration) => migration.version));
    const missing = expected.filter((version) => !found.has(version));
    if (missing.length) {
      return { compatible: false, reason: "Sequencia incompleta; versoes ausentes: " + missing.join(", "), pendingCount: pending.length, pending };
    }
    const destructive = pending.filter((migration) => migration.isDestructive);
    if (destructive.length) {
      return { compatible: false, reason: "Migration destrutiva bloqueada: " + destructive.map((migration) => migration.file).join(", "), pendingCount: pending.length, pending };
    }
    return { compatible: true, pendingCount: pending.length, pending };
  }

  async validateFreshDatabaseAuthorization({ targetSchema, databaseName, approvalToken, emptyDatabaseVerified, now = Date.now() }) {
    if (emptyDatabaseVerified !== true) throw new Error("Banco vazio nao foi comprovado por consulta somente leitura.");
    if (approvalToken !== FRESH_DATABASE_APPROVAL_TOKEN) throw new Error("Aprovacao explicita INITIALIZE_EMPTY_DATABASE_V41 nao fornecida.");
    if (!databaseName || typeof databaseName !== "string" || !/^[A-Za-z0-9_-]{1,63}$/.test(databaseName)) {
      throw new Error("Database name de destino invalido ou ausente.");
    }
    const migrations = await this.scanMigrationFiles();
    const compatibility = this.evaluateCompatibility(0, targetSchema, migrations);
    if (!compatibility.compatible) throw new Error(compatibility.reason);
    return Object.freeze({
      authorized: true,
      freshDatabase: true,
      databaseName,
      installedSchema: 0,
      targetSchema,
      pending: compatibility.pending.map(({ version, file, sha256 }) => ({ version, file, sha256 })),
      approvedSchemaVersion: this.approvedSchemaVersion,
      validatedAt: new Date(now).toISOString(),
      executionPerformed: false,
    });
  }
  async validateExecutionAuthorization({
    installedSchema, targetSchema, databaseName, backupPath, manifestPath,
    approvalToken, now = Date.now(),
  }) {
    const migrations = await this.scanMigrationFiles();
    const compatibility = this.evaluateCompatibility(installedSchema, targetSchema, migrations);
    if (!compatibility.compatible) throw new Error(compatibility.reason);
    if (approvalToken !== MIGRATION_APPROVAL_TOKEN) throw new Error("Aprovacao explicita APPLY_SCHEMA_V41 nao fornecida.");
    if (!databaseName || typeof databaseName !== "string" || !/^[A-Za-z0-9_-]{1,63}$/.test(databaseName)) {
      throw new Error("Database name de destino invalido ou ausente.");
    }
    if (!backupPath || !manifestPath) throw new Error("Backup e manifesto sao obrigatorios.");

    const [manifestText, backupStat] = await Promise.all([
      fs.readFile(manifestPath, "utf8"),
      fs.stat(backupPath),
    ]);
    const manifest = JSON.parse(manifestText);
    if (!backupStat.isFile() || backupStat.size < 128) throw new Error("Backup ausente, invalido ou truncado.");
    if (manifest.format !== "postgres-custom" || manifest.verifiedRestore !== true) {
      throw new Error("Backup PostgreSQL precisa ter restore isolado verificado.");
    }
    if (manifest.database !== databaseName) throw new Error("Database name do backup nao corresponde ao destino informado.");
    if (manifest.schemaVersion !== String(installedSchema) && manifest.schemaVersion !== "V" + installedSchema) {
      throw new Error("Schema do backup nao corresponde ao schema instalado.");
    }
    if (manifest.verifiedRestoreFlywayVersion !== String(installedSchema)) {
      throw new Error("Versao Flyway do restore nao corresponde ao schema instalado.");
    }

    const createdAt = Date.parse(manifest.createdAtUtc || "");
    const verifiedAt = Date.parse(manifest.verifiedRestoreAtUtc || "");
    if (!Number.isFinite(createdAt) || !Number.isFinite(verifiedAt) ||
        verifiedAt < createdAt || verifiedAt > now ||
        now - createdAt > MAX_BACKUP_AGE_MS || now - verifiedAt > MAX_BACKUP_AGE_MS) {
      throw new Error("Backup ou restore expirado/invalido: gere e valide backup novo (maximo 24 horas).");
    }

    const encrypted = manifest.clientSideEncryption?.enabled === true;
    let expectedHash;
    if (encrypted) {
      const encryption = manifest.clientSideEncryption;
      if (encryption.encryptedFile !== path.basename(backupPath)) {
        throw new Error("Nome do backup criptografado nao corresponde ao manifesto.");
      }
      if (Number(encryption.encryptedBytes) !== backupStat.size) {
        throw new Error("Tamanho do backup criptografado nao corresponde ao manifesto.");
      }
      expectedHash = encryption.encryptedSha256;
    } else {
      if (manifest.file !== path.basename(backupPath)) throw new Error("Nome do backup nao corresponde ao manifesto.");
      if (Number(manifest.bytes) !== backupStat.size) throw new Error("Tamanho do backup nao corresponde ao manifesto.");
      expectedHash = manifest.sha256;
    }

    const actualHash = await hashFile(backupPath);
    if (actualHash !== String(expectedHash || "").toLowerCase()) {
      throw new Error("SHA-256 do backup nao corresponde ao manifesto.");
    }

    return Object.freeze({
      authorized: true,
      databaseName,
      installedSchema,
      targetSchema,
      pending: compatibility.pending.map(({ version, file, sha256 }) => ({ version, file, sha256 })),
      backupPath: path.resolve(backupPath),
      backupSha256: actualHash,
      approvedSchemaVersion: this.approvedSchemaVersion,
      validatedAt: new Date(now).toISOString(),
      executionPerformed: false,
    });
  }
}

async function hashFile(filePath) {
  const hash = crypto.createHash("sha256");
  const file = await fs.open(filePath, "r");
  try {
    const buffer = Buffer.alloc(1024 * 1024);
    let bytesRead;
    do {
      ({ bytesRead } = await file.read(buffer, 0, buffer.length, null));
      if (bytesRead > 0) hash.update(buffer.subarray(0, bytesRead));
    } while (bytesRead > 0);
  } finally {
    await file.close();
  }
  return hash.digest("hex");
}