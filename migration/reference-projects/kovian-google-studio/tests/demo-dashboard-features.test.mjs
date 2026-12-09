import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const appCode = readFileSync(new URL("../src/App.tsx", import.meta.url), "utf8");

test("DemoDashboard supports Day, Week and List views with date navigation", () => {
  assert.match(appCode, /agendaView === "list"/);
  assert.match(appCode, /agendaView === "day"/);
  assert.match(appCode, /agendaView === "week"/);
  assert.match(appCode, /shiftDate\(-1\)/);
  assert.match(appCode, /shiftDate\(1\)/);
});

test("DemoDashboard enables customer editing, detail view, and restoration", () => {
  assert.match(appCode, /setCustomerDetail/);
  assert.match(appCode, /setEditingCustomer/);
  assert.match(appCode, /restoreCustomer/);
  assert.match(appCode, /saveEditedCustomer/);
});

test("DemoDashboard supports group sessions creation, waitlist, and attendance check-in", () => {
  assert.match(appCode, /enrollInGroupSession/);
  assert.match(appCode, /checkInGroupSession/);
  assert.match(appCode, /modal === "groupSession"/);
  assert.match(appCode, /groupCapacity/);
});

test("DemoDashboard supports service catalog editing and active/inactive toggle", () => {
  assert.match(appCode, /setEditingService/);
  assert.match(appCode, /saveEditedService/);
  assert.match(appCode, /toggleServiceStatus/);
});

test("DemoDashboard formats tabular metrics and preserves safe CSV export", () => {
  assert.match(appCode, /tabular-nums/);
  assert.match(appCode, /isCsvFormulaLike/);
  assert.match(appCode, /exportCsv\("kovian-clientes-demo\.csv"/);
  assert.match(appCode, /exportCsv\("kovian-agenda-demo\.csv"/);
  assert.match(appCode, /exportCsv\("kovian-financeiro-demo\.csv"/);
  assert.match(appCode, /exportCsv\("kovian-servicos-demo\.csv"/);
  assert.match(appCode, /exportCsv\("kovian-contratos-demo\.csv"/);
});
