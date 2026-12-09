import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

const root = new URL('../', import.meta.url);
const migration = readFileSync(new URL('../apps/api/src/main/resources/db/migration/V43__external_calendar_sync_foundation.sql', import.meta.url), 'utf8');
const service = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/calendar/service/CalendarSyncService.java', import.meta.url), 'utf8');
const controller = readFileSync(new URL('../apps/api/src/main/java/com/kovian/api/calendar/web/CalendarSyncController.java', import.meta.url), 'utf8');

test('calendar sync migration enforces tenant RLS for every new table', () => {
  for (const table of ['calendar_sync_connections','calendar_sync_event_links','calendar_sync_outbox']) {
    assert.match(migration, new RegExp('CREATE TABLE IF NOT EXISTS public\\.' + table));
    assert.match(migration, /ENABLE ROW LEVEL SECURITY/);
    assert.match(migration, /FORCE ROW LEVEL SECURITY/);
    assert.match(migration, /WITH CHECK/);
  }
});

test('calendar connection metadata stores credential references, never bearer secrets', () => {
  assert.match(migration, /credential_reference VARCHAR/);
  assert.doesNotMatch(migration, /access_token|refresh_token|client_secret|app_specific_password/i);
  assert.ok(service.includes('accessToken==null || accessToken.isBlank()'));
});

test('calendar sync starts disabled and defaults to import-only', () => {
  assert.match(migration, /direction VARCHAR\(24\) NOT NULL DEFAULT 'IMPORT_ONLY'/);
  assert.match(migration, /enabled BOOLEAN NOT NULL DEFAULT FALSE/);
  assert.match(controller, /NOT_CONFIGURED/);
  assert.match(controller, /false,"Google Calendar API"/);
});

test('three providers have independent adapters and protocol boundaries', () => {
  const base = new URL('../apps/api/src/main/java/com/kovian/api/calendar/provider/', import.meta.url);
  for (const [file, provider] of [
    ['GoogleCalendarClient.java','GOOGLE'],
    ['ICloudCalendarClient.java','ICLOUD'],
    ['OutlookCalendarClient.java','OUTLOOK'],
  ]) {
    const content = readFileSync(new URL(file, base), 'utf8');
    assert.match(content, new RegExp('return CalendarProvider\.' + provider));
    assert.match(content, /UnsupportedOperationException/);
  }
});
