import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const controller = readFileSync(
  new URL("../apps/api/src/main/java/com/kovian/api/tenant/WorkspaceProvisioningController.java", import.meta.url),
  "utf8",
);
const migration = readFileSync(
  new URL("../apps/api/src/main/resources/db/migration/V41__kovian_ai_physical_evaluation_and_evolution.sql", import.meta.url),
  "utf8",
);

test("workspace provisioning establishes transaction-local OIDC context before identity-scoped replay lookup", () => {
  const issuerContext = controller.indexOf("set_config('kovian.auth_issuer'");
  const subjectContext = controller.indexOf("set_config('kovian.auth_subject'");
  const replayLookup = controller.indexOf("FROM workspace_provisioning_requests");

  assert.notEqual(issuerContext, -1);
  assert.notEqual(subjectContext, -1);
  assert.notEqual(replayLookup, -1);
  assert.ok(issuerContext < replayLookup);
  assert.ok(subjectContext < replayLookup);
});

test("workspace provisioning request RLS is restricted to the verified OIDC identity", () => {
  assert.match(migration, /ALTER TABLE public\.workspace_provisioning_requests ENABLE ROW LEVEL SECURITY/);
  assert.match(migration, /ALTER TABLE public\.workspace_provisioning_requests FORCE ROW LEVEL SECURITY/);
  assert.match(migration, /CREATE POLICY kovian_workspace_provisioning_identity[\s\S]*?FOR ALL TO kovian_app, kovian_runtime/);
  assert.match(migration, /identity_issuer = NULLIF\(current_setting\('kovian\.auth_issuer', true\), ''\)/);
  assert.match(migration, /external_subject = NULLIF\(current_setting\('kovian\.auth_subject', true\), ''\)/);
  assert.match(migration, /WITH CHECK \([\s\S]*?kovian\.auth_subject/);
});