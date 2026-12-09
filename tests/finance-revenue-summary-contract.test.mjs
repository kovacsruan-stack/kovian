import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const controller = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/finance/FinanceDocumentController.java", import.meta.url), "utf8");
const api = readFileSync(new URL("../src/lib/api.ts", import.meta.url), "utf8");
const panel = readFileSync(new URL("../src/components/MyDayPanel.tsx", import.meta.url), "utf8");

test("finance revenue summary is tenant scoped and validates date range and timezone", () => {
  assert.match(controller, /@RequestMapping\("\/api\/tenants\/\{tenantSlug\}\/finance\/documents"\)/);
  assert.match(controller, /@TenantScoped/);
  assert.match(controller, /resolveActiveMembership\(authentication, tenantSlug\)/);
  assert.match(controller, /ZoneId\.of\(timeZone\)/);
  assert.match(controller, /monthStart\.isAfter\(endDate\) \|\| rollingStart\.isAfter\(endDate\)/);
});

test("finance revenue summary aggregates settlement records by currency and business timezone without list limit", () => {
  assert.match(controller, /FROM finance_document_settlements s/);
  assert.match(controller, /JOIN finance_documents d ON d\.tenant_id = s\.tenant_id AND d\.id = s\.document_id/);
  assert.match(controller, /d\.kind = 'RECEIVABLE'/);
  assert.match(controller, /DATE\(s\.occurred_at AT TIME ZONE \?\)/);
  assert.match(controller, /s\.occurred_at >= \(CAST\(\? AS date\)::timestamp AT TIME ZONE \?\)/);
  assert.match(controller, /s\.occurred_at < \(\(CAST\(\? AS date\) \+ INTERVAL '1 day'\)::timestamp AT TIME ZONE \?\)/);
  assert.match(controller, /GROUP BY d\.currency/);
  assert.doesNotMatch(controller.slice(controller.indexOf('@GetMapping("/revenue-summary")'), controller.indexOf('@GetMapping\n')), /LIMIT \?/);
});

test("dashboard KPIs use the backend aggregate while paginated documents remain for operational lists", () => {
  assert.match(api, /getFinanceRevenueSummary/);
  assert.match(panel, /getFinanceRevenueSummary\(tenantSlug/);
  assert.match(panel, /financeSummary\.find/);
  assert.match(panel, /listFinanceDocuments\(tenantSlug, apiOptions, 200\)/);
  assert.doesNotMatch(panel, /financeDocumentsMayBeTruncated/);
});
