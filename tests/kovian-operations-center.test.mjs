import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const panel = readFileSync(new URL("../src/components/MyDayPanel.tsx", import.meta.url), "utf8");
const styles = readFileSync(new URL("../src/styles.css", import.meta.url), "utf8");

test("Central de Operações derives priorities from live dashboard data and provides module actions", () => {
  assert.match(panel, /kovian-operations-center/);
  assert.match(panel, /activeStudentsCount/);
  assert.match(panel, /todayBookings\.length/);
  assert.match(panel, /overdueReceivables\.length/);
  assert.match(panel, /dynamicActions\.map/);
  assert.match(panel, /onNavigateToFinance/);
  assert.match(panel, /onNavigateToTrainer/);
  assert.match(panel, /onNavigateToMessages/);
  assert.match(panel, /aria-labelledby="kovian-operations-title"/);
});

test("Central de Operações is responsive and uses the KOVIAN dark token system", () => {
  assert.match(styles, /\.kovian-operations-center[\s\S]*?var\(--kovian-text\)/);
  assert.match(styles, /\.kovian-operations-grid[\s\S]*?repeat\(4, minmax\(0, 1fr\)\)/);
  assert.match(styles, /@media \(max-width: 620px\)[\s\S]*?\.kovian-operations-grid \{ grid-template-columns: 1fr/);
});

test("dashboard monthly revenue uses an unbounded backend settlement aggregate", () => {
  assert.match(panel, /getFinanceRevenueSummary/);
  assert.match(panel, /financeSummary\.find/);
  assert.match(panel, /financeSummaryError/);
  assert.match(panel, /currentMonthOtherCurrencyTotals/);
  assert.doesNotMatch(panel, /financeDocumentsMayBeTruncated/);
  assert.doesNotMatch(panel, /Base limitada aos 200 lançamentos/);
});

test("dashboard 30-day revenue uses backend settlement dates and tenant timezone", () => {
  assert.match(panel, /rollingStartDate/);
  assert.match(panel, /rollingAmount/);
  assert.match(panel, /formattedPast30DaysRevenue/);
  assert.match(panel, /Indicadores financeiros indisponíveis/);
});

test("finance summary API client validates dates, range, timezone and calls tenant-scoped endpoint", () => {
  const api = readFileSync(new URL("../src/lib/api.ts", import.meta.url), "utf8");
  assert.match(api, /export type FinanceRevenueSummary/);
  assert.match(api, /getFinanceRevenueSummary/);
  assert.match(api, /finance\/documents\/revenue-summary/);
  assert.match(api, /Invalid business timezone for finance revenue summary/);
});

test("dashboard attendance rate uses the Studio timezone and an inclusive 30-calendar-day window", () => {
  assert.match(panel, /firstThirtyDayKey/);
  assert.match(panel, /dateKeyInTimeZone\(startsAt, safeTimeZone\)/);
  assert.match(panel, /bookingDateKey >= firstThirtyDayKey && bookingDateKey <= todayKey/);
  assert.match(panel, /\[bookings, firstThirtyDayKey, safeTimeZone, todayKey\]/);
});
