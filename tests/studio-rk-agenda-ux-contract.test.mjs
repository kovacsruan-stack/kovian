import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";

const calendar = readFileSync(
  new URL("../src/components/OperationalCalendar.tsx", import.meta.url),
  "utf8",
);
const theme = readFileSync(
  new URL("../src/styles/studio-rk-redesign.css", import.meta.url),
  "utf8",
);
const authGate = readFileSync(
  new URL("../src/AuthGate.tsx", import.meta.url),
  "utf8",
);

test("agenda metrics are derived from real booking statuses, not hard-coded demo values", () => {
  assert.match(calendar, /visibleBookings\.filter\(\(booking\) => booking\.status === "CONFIRMED"\)/);
  assert.match(calendar, /visibleBookings\.filter\(\(booking\) => booking\.status === "PENDING"\)/);
  assert.match(calendar, /visibleBookings\.filter\(\(booking\) => booking\.status === "NO_SHOW"\)/);
  assert.match(calendar, /visibleBookings\.filter\(\(booking\) => booking\.status === "COMPLETED"\)/);
  assert.match(calendar, /<strong>\{visibleBookings\.length\}<\/strong>/);
});

test("agenda retains day, week and month calendar modes and status filtering", () => {
  assert.match(calendar, /\["day", "week", "month"\]/);
  assert.match(calendar, /BookingStatusFilter/);
  assert.match(calendar, /onSelectedDateChange/);
  assert.match(calendar, /onSelectBooking/);
});

test("agenda uses a dedicated dark premium theme without replacing the authenticated workspace", () => {
  assert.match(theme, /KOVIAN 2\.0 — Agenda & Presença premium workspace/);
  assert.match(theme, /data-active-area="agenda"/);
  assert.match(theme, /agenda-overview-card\.is-purple/);
  assert.match(theme, /agenda-overview-card\.is-green/);
  assert.match(theme, /agenda-overview-card\.is-blue/);
  assert.match(theme, /agenda-overview-card\.is-orange/);
  assert.match(authGate, /<OperationalCalendar/);
  assert.match(authGate, /<SessionAttendancePanel/);
});

test("month view exposes a selected-day operational list with real booking actions", () => {
  assert.ok(calendar.includes("const selectedDayBookings = bookingsByDay.get(selectedDate)"));
  assert.match(calendar, /operational-month-layout/);
  assert.match(calendar, /operational-selected-day-panel/);
  assert.ok(calendar.includes("selectedDayBookings.map((booking) =>"));
  assert.ok(calendar.includes("onSelectBooking(booking)"));
  assert.ok(calendar.includes("timeZone: \"UTC\""));
  assert.match(calendar, /onCreateBooking/);
  assert.match(calendar, /Dia livre por enquanto/);
  assert.match(theme, /Agenda split-view month and selected-day panel/);
  assert.match(theme, /operational-selected-day-item/);
  assert.match(theme, /Agenda attendance roster visual system/);
  assert.match(theme, /session-attendance-student-actions/);
});


test("contextual booking creation preselects the chosen date at an editable default time", () => {
  const authPath = new URL("../src/AuthGate.tsx", import.meta.url);
  const auth = readFileSync(authPath, "utf8");
  assert.match(calendar, /onCreateBooking\(selectedDate\)/);
  assert.match(auth, /onCreateBooking=\{\(date, time\) =>/);
  assert.match(auth, /const targetTime = time \?\? "09:00"/);
  assert.match(calendar, /operational-selected-day-metrics/);
  assert.match(theme, /Agenda selected-day metrics and quick scheduling/);
});

test("month date controls expose selected state to assistive technology", () => {
  assert.ok(calendar.includes('aria-label={"Selecionar dia " + day}'));
  assert.match(calendar, /aria-pressed=\{day === selectedDate\}/);
  assert.match(theme, /operational-selected-day-item:focus-visible/);
});


test("week and day timeline slots open a booking at the exact hour", () => {
  assert.match(calendar, /operational-timeline-create-slot/);
  assert.match(calendar, /onCreateBooking\(day, String\(hour\)\.padStart\(2, "0"\) \+ ":00"\)/);
  assert.match(authGate, /onCreateBooking=\{\(date, time\) =>/);
  assert.match(authGate, /startsAt: targetDate \+ "T" \+ targetTime/);
  assert.match(theme, /Agenda timeline slot creation/);
});

test("agenda remains responsive for tablet and mobile breakpoints", () => {
  assert.match(theme, /@media \(max-width:980px\)/);
  assert.match(theme, /@media \(max-width:640px\)/);
});

test("agenda renders real selected-day class sessions and capacity from authenticated API data", () => {
  assert.match(calendar, /sessions\?: ScheduledSession\[\]/);
  assert.match(calendar, /sessions\.filter\(\(session\) => datePartsInZone\(session\.startsAt, timeZone\) === selectedDate/);
  assert.match(calendar, /selectedDaySessions\.reduce\(\(total, session\) => total \+ session\.capacity/);
  assert.match(calendar, /selectedDaySessions\.reduce\(\(total, session\) => total \+ session\.enrolledCount/);
  assert.match(calendar, /operational-selected-day-session/);
  assert.match(calendar, /\{session\.enrolledCount\}\/\{session\.capacity\} inscritos/);
  assert.match(readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8"), /sessions=\{sessions\}/);
  assert.match(theme, /operational-selected-day-sessions/);
});


test("quick check-in uses the existing tenant-scoped enrollment check-in API", () => {
  const widget = readFileSync(new URL("../src/components/QuickCheckIn.tsx", import.meta.url), "utf8");
  const authGate = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
  assert.match(widget, /onCheckIn: \(session: ScheduledSession, customerId: string\) => Promise<void>/);
  assert.match(widget, /customer\.status === "ACTIVE"/);
  assert.match(authGate, /const registerQuickCheckIn = async/);
  assert.match(authGate, /listEnrollments\(selected\.tenantSlug, session\.id, apiOptions\)/);
  assert.match(authGate, /checkInEnrollment\(selected\.tenantSlug, session\.id, enrollment\.id, apiOptions\)/);
  assert.match(authGate, /item\.customerId === customerId && item\.status === "BOOKED"/);
  assert.match(authGate, /<QuickCheckIn/);
});


test("agenda exposes upcoming classes and functional quick navigation actions", () => {
  const support = readFileSync(new URL("../src/components/AgendaSupportPanel.tsx", import.meta.url), "utf8");
  const authGate = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
  assert.match(support, /session\.status === "SCHEDULED"/);
  assert.match(support, /new Date\(session\.startsAt\)\.getTime\(\) >= Date\.now\(\)/);
  assert.match(support, /onOpenCalendar/);
  assert.match(support, /onCreateClass/);
  assert.match(support, /onOpenAttendance/);
  assert.match(support, /onOpenMakeups/);
  assert.match(authGate, /setAgendaSubArea\("classes"\)/);
  assert.match(authGate, /setAgendaSubArea\("credits"\)/);
  assert.match(authGate, /<AgendaSupportPanel/);
});


test("class sessions appear as first-class events in month, week and day calendar views", () => {
  assert.match(calendar, /getOperationalTimelineHours\(\[\.\.\.visibleBookings, \.\.\.sessions\]/);
  assert.match(calendar, /operational-month-session/);
  assert.match(calendar, /operational-timeline-session/);
  assert.match(calendar, /const hourSessions = sessions\.filter/);
  assert.match(calendar, /aria-label=\{`\$\{day\}, \$\{dayBookings\.length\} atendimento\(s\), \$\{daySessions\.length\} turma\(s\)`\}/);
  assert.match(theme, /Class sessions are first-class calendar events/);
});

test("agenda overview cards show selected-day confirmations and no-shows, not period totals", () => {
  assert.match(calendar, /const selectedDayConfirmed = selectedDayBookings\.filter/);
  assert.match(calendar, /const selectedDayNoShows = selectedDayBookings\.filter/);
  assert.match(calendar, /\{selectedDayConfirmed\} confirmados no dia selecionado/);
  assert.match(calendar, /\{selectedDayNoShows\}/);
  assert.doesNotMatch(calendar, /confirmados no perÃ­odo visÃ­vel/);
});

