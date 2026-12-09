import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { createRequire } from "node:module";
import { runInNewContext } from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");

const read = (path) => readFile(new URL(path, import.meta.url), "utf8");

test("operational calendar exposes day, week and month views and renders real booking records", async () => {
  const component = await read("../src/components/OperationalCalendar.tsx");
  assert.match(component, /export const OperationalCalendar/);
  assert.match(component, /\["day",\s*"week",\s*"month"\]/);
  assert.match(component, /onSelectBooking\(booking\)/);
  assert.match(component, /bookingsByDay/);
  assert.match(component, /operational-month-grid/);
  assert.match(component, /operational-timeline-grid/);
  assert.match(component, /Nenhum atendimento neste período/);
  assert.match(component, /aria-label="Visualização da agenda"/);
});

test("calendar query range is timezone aware and uses half-open day boundaries", async () => {
  const calendar = await read("../src/lib/operational-calendar.ts");
  const authGate = await read("../src/AuthGate.tsx");
  assert.match(calendar, /Intl\.DateTimeFormat\("en-CA",\s*\{[\s\S]*?timeZone/);
  assert.match(calendar, /dayAfterLast/);
  assert.match(calendar, /localMidnightToIso\(firstDay, safeTimeZone\)/);
  assert.match(calendar, /localMidnightToIso\(dayAfterLast, safeTimeZone\)/);
  assert.match(authGate, /getOperationalCalendarRange\(agendaFocusDate, agendaView, tenantTimezone/);
  assert.match(authGate, /limit:\s*200/);
  assert.match(authGate, /from:\s*range\.from/);
  assert.match(authGate, /to:\s*range\.to/);
  assert.match(authGate, /onSelectBooking=\{setSelectedAgendaBooking\}/);
});

test("calendar range calculations respect workspace timezone including daylight-saving transitions", async () => {
  const source = await read("../src/lib/operational-calendar.ts");
  const compiled = ts.transpileModule(source, {
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 },
  }).outputText;
  const module = { exports: {} };
  runInNewContext(compiled, { module, exports: module.exports });
  const getRange = module.exports.getOperationalCalendarRange;

  assert.deepEqual(
    JSON.parse(JSON.stringify(getRange("2026-11-11", "day", "America/Sao_Paulo"))),
    { from: "2026-11-11T03:00:00.000Z", to: "2026-11-12T03:00:00.000Z" },
  );
  assert.deepEqual(
    JSON.parse(JSON.stringify(getRange("2026-11-11", "week", "America/Sao_Paulo"))),
    { from: "2026-11-09T03:00:00.000Z", to: "2026-11-16T03:00:00.000Z" },
  );
  assert.deepEqual(
    JSON.parse(JSON.stringify(getRange("2026-11-11", "month", "America/Sao_Paulo"))),
    { from: "2026-11-01T03:00:00.000Z", to: "2026-12-01T03:00:00.000Z" },
  );
  assert.deepEqual(
    JSON.parse(JSON.stringify(getRange("2026-03-08", "day", "America/New_York"))),
    { from: "2026-03-08T05:00:00.000Z", to: "2026-03-09T04:00:00.000Z" },
  );
  assert.throws(() => getRange("2026-02-30", "day", "America/Sao_Paulo"), /Data inválida/);
  assert.throws(() => getRange("2026-11-11", "day", "Invalid/Timezone"), /Fuso horário inválido/);
});

test("agenda navigation separates calendar, list, classes, credits and setup", async () => {
  const authGate = await read("../src/AuthGate.tsx");
  assert.match(authGate, /setAgendaSubArea[\s\S]*?\("appointments"\)/);
  for (const label of ["Calendário", "Lista de atendimentos", "Turmas", "Reposições", "Configurações"]) {
    assert.ok(authGate.includes(label), `Missing agenda destination: ${label}`);
  }
  assert.match(authGate, /agendaSubArea === "settings"/);
  assert.match(authGate, /agendaSubArea === "classes"/);
  assert.match(authGate, /agendaSubArea === "credits"/);
  assert.match(authGate, /agendaBookings\.map\(item/);
  assert.match(authGate, /setAgendaBookings\(old => old\.map/);
});

test("calendar pagination loads further records on demand with tenant/range guards and deduplication", async () => {
  const authGate = await read("../src/AuthGate.tsx");
  const component = await read("../src/components/OperationalCalendar.tsx");
  const styles = await read("../src/styles/studio-rk-redesign.css");

  assert.match(authGate, /const \[agendaLoadingMore, setAgendaLoadingMore\] = useState\(false\)/);
  assert.match(authGate, /agendaRequestKeyRef = useRef\(""\)/);
  assert.match(authGate, /limit:\s*200,\s*offset,/);
  assert.match(authGate, /const offset = agendaBookings\.length/);
  assert.match(authGate, /Não foi possível determinar o período da agenda/);
  assert.match(component, /timeZone: "UTC"/);
  assert.match(authGate, /knownIds = new Set\(current\.map\(\(booking\) => booking\.id\)\)/);
  assert.match(authGate, /uniqueNextPage = nextPage\.filter/);
  assert.match(authGate, /knownIds\.add\(booking\.id\)/);
  assert.match(authGate, /agendaRequestKeyRef\.current !== requestKey/);
  assert.match(authGate, /onLoadMore=\{loadMoreAgendaBookings\}/);
  assert.match(authGate, /agendaHasMore && \([\s\S]*?loadMoreAgendaBookings\(\)/);
  assert.match(component, /loadingMore\?: boolean/);
  assert.match(component, /onLoadMore\?: \(\) => void/);
  assert.match(component, /Carregar mais atendimentos/);
  assert.match(component, /disabled=\{loadingMore\}/);
  assert.match(styles, /\.operational-calendar-load-more/);
});

test("selected agenda booking exposes the real status actions without leaving the calendar", async () => {
  const authGate = await read("../src/AuthGate.tsx");
  assert.match(authGate, /agenda-booking-detail/);
  assert.match(authGate, /changeBookingStatus\(selectedAgendaBooking,"CONFIRMED"\)/);
  assert.match(authGate, /changeBookingStatus\(selectedAgendaBooking,"COMPLETED"\)/);
  assert.match(authGate, /changeBookingStatus\(selectedAgendaBooking,"NO_SHOW"\)/);
  assert.match(authGate, /changeBookingStatus\(selectedAgendaBooking,"CANCELLED"\)/);
  assert.match(authGate, /setSelectedAgendaBooking\(current => current\?\.id === updated\.id \? updated : current\)/);
});

test("tracking nested modules are not hidden by global active-area visibility rules", async () => {
  const styles = await read("../src/styles.css");
  const hub = await read("../src/components/TrackingHubPanel.tsx");
  assert.doesNotMatch(styles, /data-active-area="tracking"\]\s*\[data-module\]:not\(\[data-module="tracking"\]\)/);
  for (const tab of ["workouts", "assessments", "nutrition", "ai", "evolution"]) {
    assert.ok(hub.includes(`key: "${tab}"`) || hub.includes(`activeTab === "${tab}"`));
  }
  assert.match(hub, /data-submodule="workouts"/);
  assert.match(hub, /data-submodule="assessments"/);
  assert.match(hub, /data-submodule="nutrition"/);
  assert.match(hub, /data-submodule="ai"/);
  assert.match(hub, /data-submodule="evolution"/);
  assert.match(hub, /aria-pressed=\{isSelected\}/);
});

test("finance overview groups totals by currency and avoids cross-currency sums", async () => {
  const authGate = await read("../src/AuthGate.tsx");
  assert.match(authGate, /const financeCurrencySummary = useMemo/);
  assert.match(authGate, /new Map<string, \{ receivable: number; payable: number; openCount: number \}>/);
  assert.match(authGate, /totals\.set\(document\.currency, current\)/);
  assert.match(authGate, /finance-currency-card/);
  assert.match(authGate, /formatLedgerAmount\(totals\.receivable\.toFixed\(2\), currency\)/);
  assert.match(authGate, /formatLedgerAmount\(totals\.payable\.toFixed\(2\), currency\)/);
});

test("finance operational and accounting areas are separated and forms are on demand", async () => {
  const authGate = await read("../src/AuthGate.tsx");
  const financeTabs = ["Visão geral", "A receber", "A pagar", "Contabilidade", "Cobranças de alunos"];
  for (const label of financeTabs) assert.ok(authGate.includes(label), `Missing finance destination: ${label}`);
  assert.match(authGate, /financeDocumentFormOpen/);
  assert.match(authGate, /financeSubArea === "accounting"/);
  assert.match(authGate, /financeSubArea === "charges"/);
  assert.match(authGate, /financeDocumentsForView\.map/);
  assert.doesNotMatch(authGate, /false && !financeSettlementForm\.documentId/);
  assert.match(authGate, /setFinanceDocumentFormOpen\(false\)/);
});

test("platform subscription and assistant operations are isolated under Administration", async () => {
  const authGate = await read("../src/AuthGate.tsx");
  assert.match(authGate, /key: "assistant", title: "IA & Operações"/);
  assert.match(authGate, /key: "platform", title: "Plano KOVIAN"/);
  assert.match(authGate, /activeArea === "management" && managementSubArea === "assistant"/);
  assert.match(authGate, /activeArea === "management" && managementSubArea === "platform"/);
  assert.match(authGate, /data-module="management" aria-labelledby="saas-billing-title"/);
});

test("administration overview offers separate shortcuts and hides advanced details by default", async () => {
  const authGate = await read("../src/AuthGate.tsx");
  const styles = await read("../src/styles/studio-rk-redesign.css");

  assert.match(authGate, /managementSubArea === "all" && \(/);
  assert.match(authGate, /managementSubArea !== "all" && \(/);
  assert.match(authGate, /className="management-back-row"/);
  assert.match(authGate, /onClick=\{\(\) => setManagementSubArea\("all"\)\}/);
  assert.match(authGate, /className="management-shortcuts"/);
  for (const key of ["studio", "services", "team", "updater", "mcp", "audit", "assistant", "platform"]) {
    assert.ok(authGate.includes(`key: "${key}"`), `Missing Administration destination: ${key}`);
  }
  assert.match(authGate, /managementSubArea === "mcp" \? undefined : "none"/);
  assert.match(authGate, /managementSubArea === "team" \? undefined : "none"/);
  assert.match(authGate, /managementSubArea === "audit" \? undefined : "none"/);
  assert.match(styles, /\.management-shortcut-card\s*\{/);
});

test("redesign stylesheet is loaded after the legacy stylesheet and defines the shared design system", async () => {
  const main = await read("../src/main.tsx");
  const styles = await read("../src/styles/studio-rk-redesign.css");
  assert.ok(main.indexOf('./styles.css') < main.indexOf('./styles/studio-rk-redesign.css'));
  for (const token of ["--rk-ink", "--rk-canvas", "--rk-brand", "--rk-radius-md"]) assert.ok(styles.includes(token));
  for (const selector of [".operational-calendar", ".operational-month-grid", ".operational-timeline-grid", ".finance-subnav", ".finance-currency-grid", ".agenda-booking-detail"]) {
    assert.ok(styles.includes(selector), `Missing redesign style: ${selector}`);
  }
});


test("calendar month navigation clamps end-of-month dates and Today follows the workspace timezone", async () => {
  const source = await read("../src/lib/operational-calendar.ts");
  const component = await read("../src/components/OperationalCalendar.tsx");
  const compiled = ts.transpileModule(source, {
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 },
  }).outputText;
  const module = { exports: {} };
  runInNewContext(compiled, { module, exports: module.exports });
  const { shiftOperationalCalendarDate, getCalendarDateInTimeZone } = module.exports;

  assert.equal(shiftOperationalCalendarDate("2026-01-31", "month", 1), "2026-02-28");
  assert.equal(shiftOperationalCalendarDate("2026-03-31", "month", -1), "2026-02-28");
  assert.equal(shiftOperationalCalendarDate("2024-01-31", "month", 1), "2024-02-29");
  assert.equal(shiftOperationalCalendarDate("2026-11-11", "week", 1), "2026-11-18");
  assert.equal(getCalendarDateInTimeZone(new Date("2026-11-10T02:30:00.000Z"), "America/Sao_Paulo"), "2026-11-09");
  assert.equal(getCalendarDateInTimeZone(new Date("2026-11-10T02:30:00.000Z"), "UTC"), "2026-11-10");
  assert.match(component, /onClick=\{selectToday\}/);
  assert.match(component, /shiftOperationalCalendarDate\(selectedDate, view, direction\)/);
});


test("agenda timeline expands beyond default hours for real bookings in workspace timezone", async () => {
  const source = await read("../src/lib/operational-calendar.ts");
  const component = await read("../src/components/OperationalCalendar.tsx");
  const compiled = ts.transpileModule(source, {
    compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2022 },
  }).outputText;
  const module = { exports: {} };
  runInNewContext(compiled, { module, exports: module.exports });
  const { getOperationalTimelineHours } = module.exports;

  assert.deepEqual(
    Array.from(getOperationalTimelineHours([], ["2026-11-09"], "America/Sao_Paulo")),
    Array.from({ length: 14 }, (_, index) => index + 7),
  );
  assert.deepEqual(
    Array.from(getOperationalTimelineHours([
      { startsAt: "2026-11-09T09:00:00.000Z" },
      { startsAt: "2026-11-10T01:00:00.000Z" },
      { startsAt: "2026-11-10T15:00:00.000Z" },
      { startsAt: "invalid-date" },
    ], ["2026-11-09"], "America/Sao_Paulo")),
    Array.from({ length: 17 }, (_, index) => index + 6),
  );
  assert.deepEqual(
    Array.from(getOperationalTimelineHours([], ["2026-11-09"], "Invalid/Timezone")),
    Array.from({ length: 14 }, (_, index) => index + 7),
  );
  assert.ok(component.includes("getOperationalTimelineHours([...visibleBookings, ...sessions], dayKeys, timeZone)"));
  assert.match(component, /timelineHours\.map\(\(hour\)/);
});

test("finance workspace follows the dark violet Studio RK reference without inventing ledger data", async () => {
  const authGate = await read("../src/AuthGate.tsx");
  const styles = await read("../src/styles/studio-rk-redesign.css");
  assert.match(authGate, /data-module="finance"/);
  assert.match(authGate, /financeCurrencySummary/);
  assert.match(authGate, /formatLedgerAmount\(totals\.receivable\.toFixed\(2\), currency\)/);
  assert.match(authGate, /formatLedgerAmount\(totals\.payable\.toFixed\(2\), currency\)/);
  assert.match(styles, /\.live-panel\[data-module="finance"\]/);
  assert.match(styles, /linear-gradient\(135deg, #743bfa, #4e2bd3\)/);
  assert.match(styles, /color-scheme: dark/);
  assert.match(styles, /@media \(max-width: 760px\)/);
  assert.doesNotMatch(authGate, /28\.750|3\.420|13\.800|9\.180/);
});

