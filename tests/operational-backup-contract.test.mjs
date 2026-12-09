import { readFileSync } from 'node:fs';
import crypto from 'node:crypto';
import test from 'node:test';
import assert from 'node:assert/strict';

const backup = readFileSync(new URL('../scripts/backup-kovian-postgres.ps1', import.meta.url), 'utf8');
const verify = readFileSync(new URL('../scripts/verify-kovian-postgres-backup.ps1', import.meta.url), 'utf8');
const runbook = readFileSync(new URL('../docs/DR_RUNBOOK.md', import.meta.url), 'utf8');

test('PostgreSQL backup publishes only completed custom dumps and records integrity metadata', () => {
  assert.match(backup, /pg_dump --username=\$Username --dbname=\$Database --format=custom/);
  assert.match(backup, /\.dump\.partial/);
  assert.match(backup, /\$encryptedPartialPath = "\$encryptedPath\.partial"/);
  assert.match(backup, /Move-Item -LiteralPath \$partialPath -Destination \$finalPath/);
  assert.match(backup, /Move-Item -LiteralPath \$encryptedPartialPath -Destination \$encryptedPath -Force/);
  assert.match(backup, /Get-FileHash -LiteralPath \$finalPath -Algorithm SHA256/);
  assert.match(backup, /verifiedRestore = \$false/);
  assert.match(backup, /RetentionDays = 30/);
  assert.match(backup, /schemaVersion = \$schemaVersion/);
  assert.match(backup, /AES-256-GCM-PBKDF2-SHA256/);
  assert.match(backup, /envelopeVersion = 'KVN2'/);
  assert.match(backup, /AES-256-CBC-PBKDF2-SHA256/);
  assert.doesNotMatch(backup, /docker (rm|stop|restart) \$ContainerName/);
});

test('restore verification validates checksum, rejects partial files, and restores in a disposable isolated container', () => {
  assert.match(verify, /actualHash -ne \$manifest\.sha256/);
  assert.match(verify, /actual length|byte count/i);
  assert.match(verify, /Refusing to verify or restore an incomplete \.partial backup file/);
  assert.match(verify, /AesGcm/);
  assert.match(verify, /KVN2/);
  assert.match(verify, /docker run --detach --name \$name/);
  assert.match(verify, /pg_restore .*--exit-on-error --single-transaction/);
  assert.match(verify, /flyway_schema_history/);
  assert.match(verify, /manifest\.schemaVersion/);
  assert.match(verify, /docker rm --force \$name/);
  assert.doesNotMatch(verify, /docker rm --force \$\{?ContainerName/);
});

test('disaster recovery runbook requires encrypted storage and a verified restore drill', () => {
  assert.match(runbook, /encrypted, access-controlled storage/);
  assert.match(runbook, /SHA-256/);
  assert.match(runbook, /application smoke tests/);
});

const updateSafety = readFileSync(new URL('../scripts/verify-update-db-safety.ps1', import.meta.url), 'utf8');
const updateSafetyNode = readFileSync(new URL('../scripts/verify-update-db-safety.mjs', import.meta.url), 'utf8');

test('pre-update safety requires live Flyway metadata and a real isolated PostgreSQL restore', () => {
  assert.match(updateSafety, /flyway_schema_history/);
  assert.match(updateSafety, /backup-kovian-postgres\.ps1/);
  assert.match(updateSafety, /verify-kovian-postgres-backup\.ps1/);
  assert.match(updateSafety, /Split-Path -Parent \$PSScriptRoot/);
  assert.doesNotMatch(updateSafety, /KVN2_PGDUMP_HEADER|RandomNumberGenerator|WriteAllBytes/);
  assert.match(updateSafetyNode, /currentSchema = 32/);
});
test('KVN2 AES-256-GCM backup envelope round-trips dump bytes and rejects wrong password, tampered tag, or truncated payload', () => {
  const encodeKvn2 = (plainBytes, passphrase) => {
    const magic = Buffer.from('KVN2', 'ascii');
    const salt = crypto.randomBytes(16);
    const nonce = crypto.randomBytes(12);
    const key = crypto.pbkdf2Sync(passphrase, salt, 210000, 32, 'sha256');
    const cipher = crypto.createCipheriv('aes-256-gcm', key, nonce);
    const ciphertext = Buffer.concat([cipher.update(plainBytes), cipher.final()]);
    const tag = cipher.getAuthTag();
    return Buffer.concat([magic, salt, nonce, tag, ciphertext]);
  };

  const decodeKvn2 = (envelope, passphrase) => {
    if (envelope.length < 48) {
      throw new Error('Encrypted backup file is truncated or invalid (< 48 bytes).');
    }
    const magic = envelope.subarray(0, 4).toString('ascii');
    if (magic !== 'KVN2') {
      throw new Error(`Unsupported encrypted backup magic header: ${magic}`);
    }
    const salt = envelope.subarray(4, 20);
    const nonce = envelope.subarray(20, 32);
    const tag = envelope.subarray(32, 48);
    const ciphertext = envelope.subarray(48);
    const key = crypto.pbkdf2Sync(passphrase, salt, 210000, 32, 'sha256');
    const decipher = crypto.createDecipheriv('aes-256-gcm', key, nonce);
    decipher.setAuthTag(tag);
    return Buffer.concat([decipher.update(ciphertext), decipher.final()]);
  };

  const sampleDump = Buffer.from('PGDMP\x01\x0e\x00\x04\x08KOVIAN_SYNTHETIC_BACKUP_PAYLOAD_V30', 'utf8');
  const envelope = encodeKvn2(sampleDump, 'correct-horse-battery-staple-kovian');
  assert.equal(envelope.subarray(0, 4).toString('ascii'), 'KVN2');

  const restored = decodeKvn2(envelope, 'correct-horse-battery-staple-kovian');
  assert.deepEqual(restored, sampleDump);

  assert.throws(
    () => decodeKvn2(envelope, 'wrong-passphrase'),
    /Unsupported state or unable to authenticate data/
  );

  const tamperedTagEnvelope = Buffer.from(envelope);
  tamperedTagEnvelope[35] ^= 0xff;
  assert.throws(
    () => decodeKvn2(tamperedTagEnvelope, 'correct-horse-battery-staple-kovian'),
    /Unsupported state or unable to authenticate data/
  );

  assert.throws(
    () => decodeKvn2(envelope.subarray(0, 30), 'correct-horse-battery-staple-kovian'),
    /truncated or invalid/
  );
});

test("restore verification stamps the manifest only after successful isolated restore", async () => {
  const verifier = readFileSync(new URL("../scripts/verify-kovian-postgres-backup.ps1", import.meta.url), "utf8");
  assert.match(verifier, /\$manifest\.verifiedRestore = \$true/);
  assert.match(verifier, /Add-Member -InputObject \$manifest -NotePropertyName verifiedRestoreFlywayVersion/);
  assert.match(verifier, /Add-Member -InputObject \$manifest -NotePropertyName verifiedRestoreAtUtc/);
  assert.match(verifier, /Move-Item -LiteralPath \$manifestTempPath -Destination \$manifestFile -Force/);
});
test("database preflight is read-only and refuses schemas above V41 or failed Flyway history", () => {
  const preflight = readFileSync(new URL("../scripts/preflight-kovian-postgres.ps1", import.meta.url), "utf8");
  assert.match(preflight, /ValidateRange\(1, 41\)/);
  assert.match(preflight, /MigrationExecuted = \$false/);
  assert.match(preflight, /ReadOnly = \$true/);
  assert.match(preflight, /\$schemaVersion -gt \$ApprovedSchemaVersion/);
  assert.match(preflight, /FailedMigrationCount/);
  assert.match(preflight, /PublicRelationCount/);
  assert.match(preflight, /relkind IN/);
  assert.doesNotMatch(preflight, /flyway\s+migrate|UPDATE\s+flyway_schema_history|DROP\s+TABLE/i);
});
test("desktop migrations require a dedicated profile and explicit operator authorization", () => {
  const desktopProfile = readFileSync(new URL("../apps/api/src/main/resources/application-desktop.yml", import.meta.url), "utf8");
  const migrationProfile = readFileSync(new URL("../apps/api/src/main/resources/application-desktop-migrate.yml", import.meta.url), "utf8");
  const executor = readFileSync(new URL("../scripts/migrate-kovian-desktop.ps1", import.meta.url), "utf8");
  const authorizer = readFileSync(new URL("../scripts/authorize-kovian-migration.mjs", import.meta.url), "utf8");
  assert.match(desktopProfile, /enabled:\s*false/);
  assert.match(migrationProfile, /enabled:\s*true/);
  assert.match(migrationProfile, /target:\s*41/);
  assert.match(migrationProfile, /web-application-type:\s*servlet/);
  assert.match(executor, /INITIALIZE_EMPTY_DATABASE_V41/);
  assert.match(executor, /APPLY_SCHEMA_V41/);
  assert.match(executor, /verify-kovian-postgres-backup\.ps1/);
  assert.match(executor, /desktop,desktop-migrate/);
  assert.match(executor, /PlanOnly/);
  assert.match(executor, /EvidenceDirectory/);
  assert.match(executor, /SkipPostgresStart/);
  assert.match(executor, /if \(-not \$PlanOnly\) \{[\s\S]*?Close KOVIAN Desktop before running a schema migration/);
  assert.match(executor, /Get-FileHash/);
  assert.match(executor, /java-runtime/);
  assert.match(executor, /verifiedRestoreAtUtc/);
  assert.doesNotMatch(executor, /Get-Command node/);
  assert.match(authorizer, /validateFreshDatabaseAuthorization/);
  assert.match(authorizer, /validateExecutionAuthorization/);
  const shutdownRunner = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/desktop/DesktopMigrationShutdownRunner.java", import.meta.url), "utf8");
  assert.match(shutdownRunner, /@Profile\("desktop-migrate"\)/);
  assert.match(shutdownRunner, /applicationContext\.close\(\)/);
});