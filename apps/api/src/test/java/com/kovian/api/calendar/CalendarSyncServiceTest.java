package com.kovian.api.calendar;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.kovian.api.calendar.provider.*;
import com.kovian.api.calendar.service.CalendarSyncService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
class CalendarSyncServiceTest {
 @Test void exposesRegisteredProviders() {
  CalendarProviderClient google=mock(CalendarProviderClient.class);
  when(google.provider()).thenReturn(CalendarProvider.GOOGLE);
  assertThat(new CalendarSyncService(List.of(google)).availableProviders()).containsExactly(CalendarProvider.GOOGLE);
 }
 @Test void rejectsMissingAuthorizationBeforeProviderIo() {
  CalendarProviderClient google=mock(CalendarProviderClient.class);
  when(google.provider()).thenReturn(CalendarProvider.GOOGLE);
  CalendarSyncService service=new CalendarSyncService(List.of(google));
  assertThatIllegalStateException().isThrownBy(()->service.fetchChanges(CalendarProvider.GOOGLE,"primary",
   new CalendarSyncWindow(Instant.parse("2026-11-01T00:00:00Z"),Instant.parse("2026-11-02T00:00:00Z"),null)," "));
 }
 @Test void rejectsDuplicateAdapters() {
  CalendarProviderClient first=mock(CalendarProviderClient.class), second=mock(CalendarProviderClient.class);
  when(first.provider()).thenReturn(CalendarProvider.GOOGLE);
  when(second.provider()).thenReturn(CalendarProvider.GOOGLE);
  assertThatIllegalStateException().isThrownBy(()->new CalendarSyncService(List.of(first,second)));
 }
 @Test void validatesEventBounds() {
  assertThatIllegalArgumentException().isThrownBy(()->new CalendarEventPayload("external",null,null,"Training",null,null,
   Instant.parse("2026-11-02T12:00:00Z"),Instant.parse("2026-11-02T11:00:00Z"),false,"America/Sao_Paulo",
   "confirmed","private",List.of(),Map.of()));
 }
 @Test void validatesSyncWindowBounds() {
  assertThatIllegalArgumentException().isThrownBy(()->new CalendarSyncWindow(
   Instant.parse("2026-11-02T12:00:00Z"),Instant.parse("2026-11-02T12:00:00Z"),null));
 }
}
