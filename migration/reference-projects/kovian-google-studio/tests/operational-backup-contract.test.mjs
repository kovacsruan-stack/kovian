import { readFileSync } from 'node:fs';
import test from 'node:test';
import assert from 'node:assert/strict';

const backup = readFileSync(new URL('../scripts/backup-kovian-postgres.ps1', import.meta.url), 'utf8');
const verify = readFileSync(new URL('../scripts/verify-kovian-postgres-backup.ps1', import.meta.url), 'utf8');
const runbook = readFileSync(new URL('../docs/DR_RUNBOOK.md', import.meta.url), 'utf8');

test('PostgreSQL backup publishes only completed custom dumps and records integrity metadata', () => {
  assert.match(backup, /pg_dump --username=\$Username --dbname=\$Database --format=custom/);
  assert.match(backup, /\.dump\.partial/);
  assert.match(backup, /Move-Item -LiteralPath \$partialPath -Destination \$finalPath/);
  assert.match(backup, /Get-FileHash -LiteralPath \$finalPath -Algorithm SHA256/);
  assert.match(backup, /verifiedRestore = \$false/);
  assert.match(backup, /RetentionDays = 30/);
  assert.doesNotMatch(backup, /docker (rm|stop|restart) \$ContainerName/);
});

test('restore verification validates checksum and restores in a disposable isolated container', () => {
  assert.match(verify, /actualHash -ne \$manifest\.sha256/);
  assert.match(verify, /actual length|byte count/i);
  assert.match(verify, /docker run --detach --name \$name/);
  assert.match(verify, /pg_restore .*--exit-on-error --single-transaction/);
  assert.match(verify, /flyway_schema_history/);
  assert.match(verify, /docker rm --force \$name/);
  assert.doesNotMatch(verify, /docker rm --force \$\{?ContainerName/);
});

test('disaster recovery runbook requires encrypted storage and a verified restore drill', () => {
  assert.match(runbook, /encrypted, access-controlled storage/);
  assert.match(runbook, /SHA-256/);
  assert.match(runbook, /application smoke tests/);
});
