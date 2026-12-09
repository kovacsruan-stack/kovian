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
