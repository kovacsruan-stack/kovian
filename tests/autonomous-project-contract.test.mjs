import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";

const contract=JSON.parse(fs.readFileSync(path.join(process.cwd(),"contracts","autonomous-project-contract-v1.json"),"utf8"));

test("autonomous project contract exposes required governance",()=>{
  for(const key of contract.required)assert.ok(Object.hasOwn(contract,key),`missing required field: ${key}`);
  assert.deepEqual(contract.maturity,["M0","M1","M2","M3","M4","M5","M6","M7"]);
});

test("self-improvement requires objective evidence",()=>{
  assert.equal(contract.selfImprovement.requiresBaseline,true);
  assert.equal(contract.selfImprovement.requiresRegressionProof,true);
  assert.equal(contract.selfImprovement.requiresMeasurableGainOrNewCapability,true);
});

test("free-first policy forbids paid-only execution and silent side effects",()=>{
  assert.equal(contract.freeFirst.noPaidApiRequired,true);
  assert.ok(contract.freeFirst.localModel);
  assert.ok(contract.freeFirst.localDatabase);
  assert.ok(contract.freeFirst.localBrowser);
  assert.ok(contract.forbiddenByDefault.includes("destructiveSourceReset"));
  assert.ok(contract.forbiddenByDefault.includes("silentPush"));
  assert.ok(contract.forbiddenByDefault.includes("silentDeploy"));
});


test("autonomous project contract preserves machine-readable verification and security gates",()=>{
  assert.equal(contract.version,"1.0");
  assert.deepEqual(contract.verification,["typecheck","unit","integration","browserSmoke","security","evidence"]);
  assert.equal(contract.security.defaultDeny,true);
  assert.equal(contract.security.protectedSecrets,true);
  assert.equal(contract.security.isolatedWorktree,true);
  assert.equal(contract.security.humanApprovalForRiskyActions,true);
  assert.equal(typeof contract.acceptanceCriteria,"object");
  for(const key of ["implementation","verification","selfImprovement"])assert.equal(typeof contract.acceptanceCriteria[key],"string");
});
