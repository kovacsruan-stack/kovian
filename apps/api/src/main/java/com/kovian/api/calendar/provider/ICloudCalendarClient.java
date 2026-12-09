package com.kovian.api.calendar.provider;
import org.springframework.stereotype.Component;
/** iCloud CalDAV adapter. Requires a tenant-owned app-specific password. */
@Component
public class ICloudCalendarClient implements CalendarProviderClient {
 @Override public CalendarProvider provider() { return CalendarProvider.ICLOUD; }
 @Override public CalendarPage listChanges(String id, CalendarSyncWindow window, String token) {
  throw new UnsupportedOperationException("iCloud CalDAV is not configured.");
 }
}
