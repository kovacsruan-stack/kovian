import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const panel = readFileSync(new URL("../src/components/Student360Panel.tsx", import.meta.url), "utf8");
const api = readFileSync(new URL("../src/lib/api.ts", import.meta.url), "utf8");

test("Student 360 finance presents amounts in the contract currency instead of hardcoding BRL", () => {
  assert.match(panel, /function formatStudentCurrency\(amount: number, currency: string\)/);
  assert.match(panel, /style: "currency"/);
  assert.match(panel, /currency: currencyCode/);
  assert.match(panel, /formatStudentCurrency\(f\.totalOutstandingAmount, f\.currency\)/);
  assert.doesNotMatch(panel, /Total: R\$ \{f\?\.totalOutstandingAmount/);
});

test("Student 360 finance translates supported billing intervals and contract states", () => {
  for (const interval of ["ONE_TIME", "WEEKLY", "MONTHLY", "QUARTERLY", "YEARLY"]) {
    assert.match(panel, new RegExp(interval));
  }
  for (const status of ["ACTIVE", "FROZEN", "CANCELLED", "EXPIRED", "UNAVAILABLE"]) {
    assert.match(panel, new RegExp(status));
  }
  assert.match(panel, /formatBillingInterval\(f\.billingInterval\)/);
  assert.match(panel, /formatContractStatus\(f\.contractStatus\)/);
});

test("Student 360 does not present unavailable finance data as zero balances", () => {
  assert.match(panel, /f\?\.status === "UNAVAILABLE"/);
  assert.match(panel, /Dados indisponíveis/);
  assert.match(panel, /f\?\.openDocumentsCount \?\? "—"/);
  assert.match(panel, /Pacotes com quantidade fixa de aulas ainda não possuem saldo individual calculado/);
  assert.match(api, /status: ModuleSectionStatus/);
  assert.match(api, /financialStanding: "UP_TO_DATE" \| "PENDING" \| "OVERDUE" \| "NO_CONTRACT"/);
});
