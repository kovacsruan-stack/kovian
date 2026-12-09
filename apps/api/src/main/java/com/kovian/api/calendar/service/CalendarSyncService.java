package com.kovian.api.calendar.service;
import com.kovian.api.calendar.provider.*;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
/** Provider-neutral synchronization boundary; credential access is deliberately externalized. */
@Service
public class CalendarSyncService {
 private final Map<CalendarProvider,CalendarProviderClient> providers;
 public CalendarSyncService(List<CalendarProviderClient> clients) {
  EnumMap<CalendarProvider,CalendarProviderClient> map = new EnumMap<>(CalendarProvider.class);
  for (CalendarProviderClient client: clients) {
   Objects.requireNonNull(client);
   if (map.putIfAbsent(client.provider(),client)!=null)
    throw new IllegalStateException("Duplicate calendar provider: "+client.provider());
  }
  providers=Map.copyOf(map);
 }
 public List<CalendarProvider> availableProviders() { return List.copyOf(providers.keySet()); }
 public CalendarProviderClient.CalendarPage fetchChanges(CalendarProvider provider,String calendarId,
   CalendarSyncWindow window,String accessToken) {
  if(provider==null || calendarId==null || calendarId.isBlank()) throw new IllegalArgumentException("Provider and calendar id required.");
  if(accessToken==null || accessToken.isBlank()) throw new IllegalStateException("Provider authorization is not configured.");
  CalendarProviderClient client=providers.get(provider);
  if(client==null) throw new IllegalStateException("Provider adapter unavailable: "+provider);
  return client.listChanges(calendarId,window,accessToken);
 }
}
