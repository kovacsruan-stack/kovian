import { readFileSync } from 'node:fs';
import test from 'node:test';
import assert from 'node:assert/strict';

const integrationScript = readFileSync(new URL('../scripts/run-postgres-integration.ps1', import.meta.url), 'utf8');

test('PostgreSQL integration gate applies only the approved migration scope through V41', () => {
  assert.match(integrationScript, /V42 is intentionally excluded until its independent security review is complete/);
  assert.match(integrationScript, /V42__nutrition_module_governance_and_versions\.sql/);
  assert.match(integrationScript, /Remove-Item -LiteralPath \$unapprovedMigration -Force/);
  assert.match(integrationScript, /\[int\]\$Matches\[1\] -le 41/);
  assert.match(integrationScript, /\$expectedLatestMigrationVersion -ne 41/);
  assert.match(integrationScript, /migrations V1-V41/);
});
