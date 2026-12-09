import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const read = path => readFileSync(new URL(path, import.meta.url), "utf8");

test("group attendance exposes individual, bulk and close operations", () => {
  const api = read("../src/lib/api.ts");
  assert.match(api, /export type SessionAttendanceStatus = "ATTENDED" \| "NO_SHOW"/);
  assert.match(api, /export function updateEnrollmentAttendance/);
  assert.match(api, /export function updateSessionAttendanceBulk/);
  assert.match(api, /export function closeSessionAttendance/);
  assert.match(api, /export type AttendanceCloseResult/);
  assert.match(api, /Promise<AttendanceCloseResult>/);
});

test("attendance panel supports present, absent, bulk and close actions", () => {
  const panel = read("../src/components/SessionAttendancePanel.tsx");
  assert.match(panel, /Presente/);
  assert.match(panel, /Falta/);
  assert.match(panel, /Todos presentes/);
  assert.match(panel, /Pendentes como falta/);
  assert.match(panel, /Encerrar chamada/);
  assert.match(panel, /Alunos na lista de espera não serão alterados/);
});

test("attendance backend is tenant-scoped, transactional and audited", () => {
  const backend = read("../apps/api/src/main/java/com/kovian/api/scheduling/ScheduledSessionController.java");
  assert.match(backend, /@PostMapping\("\/\{sessionId\}\/enrollments\/\{enrollmentId\}\/attendance"\)/);
  assert.match(backend, /@PostMapping\("\/\{sessionId\}\/attendance"\)/);
  assert.match(backend, /@PostMapping\("\/\{sessionId\}\/attendance\/close"\)/);
  assert.match(backend, /FOR UPDATE/);
  assert.match(backend, /SESSION_ATTENDANCE_UPDATED/);
  assert.match(backend, /SESSION_ATTENDANCE_CLOSED/);
  assert.match(backend, /WITH changed AS/);
  assert.match(backend, /AttendanceCloseResult/);
  assert.match(backend, /status IN \('BOOKED', 'ATTENDED', 'NO_SHOW'\)/);
});


test("attendance panel catches mutation failures and exposes accessible feedback", () => {
  const panel = read("../src/components/SessionAttendancePanel.tsx");
  for (const handler of ["handleBulkAttendance", "handleEnroll", "handleAttendance", "handleCancel", "handleCloseAttendance"]) {
    assert.match(panel, new RegExp(`const ${handler} = async`));
  }
  assert.match(panel, /setActionError\(cause instanceof Error \? cause\.message/);
  assert.match(panel, /aria-live="assertive"/);
  assert.match(panel, /onClick=\{\(\) => void handleAttendance\(enrollment, "ATTENDED"\)\}/);
  assert.match(panel, /onClick=\{\(\) => void handleCancel\(enrollment\)\}/);
});
