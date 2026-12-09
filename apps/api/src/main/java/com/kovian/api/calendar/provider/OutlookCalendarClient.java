package com.kovian.api.calendar.provider;
import org.springframework.stereotype.Component;
/** Microsoft Graph adapter. Requires tenant-owned OAuth credentials. */
@Component
public class OutlookCalendarClient implements CalendarProviderClient {
 @Override public CalendarProvider provider() { return CalendarProvider.OUTLOOK; }
 @Override public CalendarPage listChanges(String id, CalendarSyncWindow window, String token) {
  throw new UnsupportedOperationException("Microsoft Graph OAuth is not configured.");
 }
}
