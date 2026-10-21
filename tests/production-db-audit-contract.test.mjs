import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const audit = readFileSync(new URL("../scripts/audit-production-db-roles.sql", import.meta.url), "utf8");

test("production database audit is read-only and reports runtime role escalation risks", () => {
  assert.match(audit, /pg_catalog\.pg_roles/);
  assert.match(audit, /rolsuper, rolcreatedb, rolcreaterole, rolbypassrls/);
  assert.match(audit, /pg_auth_members/);
  assert.match(audit, /Public tables owned by the runtime role/);
  assert.match(audit, /Tables with tenant_id but no enabled RLS/);
  assert.match(audit, /pg_catalog\.pg_policies/);
  assert.match(audit, /information_schema\.role_table_grants/);
  assert.doesNotMatch(audit, /\b(?:CREATE|ALTER|DROP|GRANT|REVOKE|INSERT|UPDATE|DELETE|TRUNCATE)\s+(?:ROLE|USER|TABLE|SCHEMA|DATABASE|POLICY|[A-Z])/i);
});
