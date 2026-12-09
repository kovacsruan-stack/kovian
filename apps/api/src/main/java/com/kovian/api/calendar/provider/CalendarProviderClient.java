package com.kovian.api.calendar.provider;
import java.util.List;
public interface CalendarProviderClient {
 CalendarProvider provider();
 CalendarPage listChanges(String calendarId, CalendarSyncWindow window, String accessToken);
 record CalendarPage(List<CalendarEventPayload> events, String nextCursor, boolean complete) {
  public CalendarPage {
   events = events == null ? List.of() : List.copyOf(events);
   if (nextCursor != null && nextCursor.length() > 4096) throw new IllegalArgumentException("Provider cursor too long.");
  }
 }
}
