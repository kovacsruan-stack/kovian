import { readFileSync } from 'node:fs';
import test from 'node:test';
import assert from 'node:assert/strict';

const controller = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/booking/PublicBookingController.java', import.meta.url), 'utf8');

test('closed weekly hours handle an intentional null RowMapper result without Optional failure', () => {
  assert.match(controller, /List<Hours> weeklyHours = jdbc\.query\([\s\S]*?return weeklyHours\.isEmpty\(\) \? null : weeklyHours\.get\(0\);/);
  assert.doesNotMatch(controller, /\(rs, row\) -> rs\.getBoolean\(1\) \? new Hours[\s\S]{0,300}\.stream\(\)\.findFirst\(\)\.orElse\(null\)/);
});

test('expired public booking holds persist EXPIRED state while the endpoint still returns HTTP 410', () => {
  assert.match(controller, /@Transactional\(noRollbackFor = ExpiredHoldException\.class\)\s+public HoldConfirmedView confirmHold/);
  assert.match(controller, /throw new ExpiredHoldException\(\);/);
  assert.match(controller, /super\(HttpStatus\.GONE, "Booking hold expired; select another time"\)/);
});


test('public booking UI shows a live hold countdown and releases expired holds from the client flow', () => {
  const page = readFileSync(new URL('../apps/web/src/PublicBookingPage.tsx', import.meta.url), 'utf8');
  assert.match(page, /holdSecondsRemaining/);
  assert.match(page, /window\.setInterval\(updateRemaining, 1000\)/);
  assert.match(page, /seconds === 0/);
  assert.match(page, /setHold\(null\)/);
  assert.match(page, /Prazo para confirmar:/);
});


test('public booking prevents confirmation after the client countdown reaches zero', () => {
  const page = readFileSync(new URL('../apps/web/src/PublicBookingPage.tsx', import.meta.url), 'utf8');
  assert.match(page, /disabled=\{submitting \|\| holdSecondsRemaining <= 0\}/);
  assert.match(page, /holdSecondsRemaining <= 0 \? "Reserva expirada"/);
});
