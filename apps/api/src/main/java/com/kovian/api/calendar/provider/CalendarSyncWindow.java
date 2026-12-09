package com.kovian.api.calendar.provider;
import java.time.Instant;
public record CalendarSyncWindow(Instant start, Instant end, String cursor) {
 public CalendarSyncWindow {
  if (start == null || end == null || !start.isBefore(end)) throw new IllegalArgumentException("Invalid sync window.");
  if (cursor != null && cursor.length() > 4096) throw new IllegalArgumentException("Cursor too long.");
 }
}
