package com.kovian.api.calendar.provider;
import org.springframework.stereotype.Component;
/** Google Calendar API adapter. Requires tenant-owned OAuth credentials. */
@Component
public class GoogleCalendarClient implements CalendarProviderClient {
 @Override public CalendarProvider provider() { return CalendarProvider.GOOGLE; }
 @Override public CalendarPage listChanges(String id, CalendarSyncWindow window, String token) {
  throw new UnsupportedOperationException("Google Calendar OAuth is not configured.");
 }
}
