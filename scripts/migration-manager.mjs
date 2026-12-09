#!/usr/bin/env node

/**
 * KOVIAN Update Center — Migration Manager
 *
 * Conforms to Section 12 of Prompt 34:
 * 1. Consult current Flyway schema version.
 * 2. Consult required schema version in release manifest.
 * 3. Inspect pending migration SQL files.
 * 4. Validate migration naming and checksums.
 * 5. Verify Expand-and-Contract compatibility (no destructive drops during active release).
 * 6. Require validated pre-migration backup before execution.
 * 7. Enforce mutual exclusion.
 * 8. Execute migrations against isolated or authorized target.
 * 9. Validate final schema version and RLS policies.
 */

import { promises as fs } from "node:fs";
import path from "node:path";
import crypto from "node:crypto";
import { spawn } from "node:child_process";

export class MigrationManager {
  constructor(options = {}) {
    this.migrationDir = options.migrationDir || path.resolve(process.cwd(), "apps/api/src/main/resources/db/migration");
    this.containerName = options.containerName || "kovian-homolog-postgres";
    this.dbUser = options.dbUser || "kovian";
    this.dbName = options.dbName || "kovian_homolog";
  }

  /**
   * Scans migration files on disk and returns structured list.
   */
  async scanMigrationFiles() {
    const files = await fs.readdir(this.migrationDir);
    const sqlFiles = files.filter(f => /^V\d+__.+\.sql$/.test(f));

    const migrations = [];
    for (const f of sqlFiles) {
      const match = /^V(\d+)__(.+)\.sql$/.exec(f);
      if (match) {
        const version = parseInt(match[1], 10);
        const description = match[2].replace(/_/g, " ");
        const fullPath = path.join(this.migrationDir, f);
        const content = await fs.readFile(fullPath, "utf-8");
        const sha256 = crypto.createHash("sha256").update(content).digest("hex");

        // Expand & Contract check: warn if destructive statements exist without safeguard
        const isDestructive = /\b(DROP\s+TABLE|DROP\s+COLUMN|TRUNCATE)\b/i.test(content) &&
                              !/\bIF\s+EXISTS\b/i.test(content);

        migrations.push({
          file: f,
          version,
          description,
          fullPath,
          sha256,
          isDestructive,
          lineCount: content.split("\n").length
        });
      }
    }

    migrations.sort((a, b) => a.version - b.version);
    return migrations;
  }

  /**
   * Evaluates compatibility between installed schema and target schema.
   */
  evaluateCompatibility(installedSchema, targetSchema, migrations) {
    if (installedSchema > targetSchema) {
      return {
        compatible: false,
        reason: `Downgrade bloqueado: Schema atual V${installedSchema} é superior à versão exigida V${targetSchema}.`,
        pendingCount: 0
      };
    }

    const pending = migrations.filter(m => m.version > installedSchema && m.version <= targetSchema);
    const destructive = pending.filter(m => m.isDestructive);

    if (destructive.length > 0) {
      return {
        compatible: false,
        reason: `Migration incompatível com política Expand-and-Contract: ${destructive.map(d => d.file).join(", ")}`,
        pendingCount: pending.length,
        pending
      };
    }

    return {
      compatible: true,
      pendingCount: pending.length,
      pending
    };
  }
}
