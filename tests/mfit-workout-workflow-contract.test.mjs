import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const contract = JSON.parse(readFileSync(new URL("../contracts/mfit-workout-workflow-v1.json", import.meta.url), "utf8"));

test("MFIT workout workflow has a guarded preview-approval-confirmation lifecycle", () => {
  assert.equal(contract.id, "mfit-workout-workflow-v1");
  assert.equal(contract.status, "local-draft-and-validation-implemented-provider-not-connected");
  assert.deepEqual(contract.transitions.DRAFT, ["VALIDATED", "CANCELLED"]);
  assert.ok(contract.transitions.PREVIEWED.includes("AWAITING_APPROVAL"));
  assert.ok(contract.transitions.AWAITING_APPROVAL.includes("CONFIRMING"));
  assert.ok(contract.transitions.CONFIRMING.includes("RECONCILIATION_REQUIRED"));
  assert.deepEqual(contract.transitions.SUCCEEDED, []);
});

test("MFIT workout workflow enforces non-bypassable approval and reconciliation invariants", () => {
  const rules = contract.invariants;
  assert.equal(rules.previewNeverMutatesProvider, true);
  assert.equal(rules.editsInvalidatePreviewAndApproval, true);
  assert.equal(rules.confirmAcceptsNoReplacementPlan, true);
  assert.equal(rules.viewerCannotApproveOrConfirm, true);
  assert.equal(rules.confirmationUsesIdempotencyKey, true);
  assert.equal(rules.unknownOutcomeRequiresReconciliationBeforeRetry, true);
  assert.equal(rules.successRequiresProviderReadBack, true);
  assert.equal(rules.noChatgptSessionCredentialReuse, true);
});

test("workout contract preserves MFIT constraints and intensifier semantics", () => {
  assert.deepEqual(contract.workoutSchema.goals, [
    "hypertrophy", "fat_reduction", "fat_reduction_and_hypertrophy",
    "definition", "conditioning", "quality_of_life"
  ]);
  assert.equal(contract.workoutSchema.createSessions.max, 14);
  assert.equal(contract.workoutSchema.intensifiers.dropSet, "separate-prescription-rows-for-changing-load-or-target");
  assert.equal(contract.workoutSchema.intensifiers.biSet, "explicit-provider-combination-group-and-preserved-exercise-order");
  assert.equal(contract.providerBoundary.backendAdapterConnected, false);
});
