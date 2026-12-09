package com.kovian.api.calendar.provider;
import java.time.Instant;
import java.util.List;
import java.util.Map;
public record CalendarEventPayload(
 String externalId, String externalEtag, String externalIcalUid,
 String title, String description, String location, Instant startsAt, Instant endsAt,
 boolean allDay, String timeZone, String status, String visibility,
 List<String> recurrenceRules, Map<String,String> metadata
) {
 public CalendarEventPayload {
  recurrenceRules = recurrenceRules == null ? List.of() : List.copyOf(recurrenceRules);
  metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
  if (externalId == null || externalId.isBlank()) throw new IllegalArgumentException("External event id is required.");
  if (title == null || title.isBlank()) throw new IllegalArgumentException("Calendar event title is required.");
  if (startsAt == null || endsAt == null || !startsAt.isBefore(endsAt)) throw new IllegalArgumentException("Calendar event interval must be valid.");
  if (title.length() > 512) throw new IllegalArgumentException("Calendar title exceeds 512 characters.");
  if (description != null && description.length() > 8192) throw new IllegalArgumentException("Description too long.");
  if (location != null && location.length() > 500) throw new IllegalArgumentException("Location too long.");
 }
}
