package com.kovian.api.calendar.web;
import com.kovian.api.calendar.provider.CalendarProvider;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantScoped;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/calendar-sync")
@TenantScoped
public class CalendarSyncController {
 private final TenantAccessService tenantAccessService;
 public CalendarSyncController(TenantAccessService tenantAccessService) { this.tenantAccessService=tenantAccessService; }
 @GetMapping("/providers")
 public ResponseEntity<List<ProviderStatus>> providers(@PathVariable String tenantSlug,
  @CurrentSecurityContext(expression="authentication") JwtAuthenticationToken authentication) {
  tenantAccessService.resolveActiveMembership(authentication,tenantSlug);
  return ResponseEntity.ok(List.of(
   new ProviderStatus(CalendarProvider.GOOGLE,"NOT_CONFIGURED",false,"Google Calendar API"),
   new ProviderStatus(CalendarProvider.ICLOUD,"NOT_CONFIGURED",false,"iCloud CalDAV"),
   new ProviderStatus(CalendarProvider.OUTLOOK,"NOT_CONFIGURED",false,"Microsoft Graph")
  ));
 }
 public record ProviderStatus(CalendarProvider provider,String status,boolean synchronizationEnabled,String integration) {}
}
