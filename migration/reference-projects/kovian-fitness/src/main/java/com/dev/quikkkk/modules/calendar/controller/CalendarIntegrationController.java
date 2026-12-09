package com.dev.quikkkk.modules.calendar.controller;

import com.dev.quikkkk.modules.calendar.dto.CalendarIntegrationResponse;
import com.dev.quikkkk.modules.calendar.enums.CalendarProvider;
import com.dev.quikkkk.modules.calendar.service.ICalendarIntegrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/calendar-integrations")
@RequiredArgsConstructor
public class CalendarIntegrationController {
    private final ICalendarIntegrationService service;
    @Value("${app.frontend.url}") private String frontendUrl;

    @GetMapping
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
    public ResponseEntity<List<CalendarIntegrationResponse>> mine() { return ResponseEntity.ok(service.getMyIntegrations()); }

    @GetMapping("/{provider}/authorize")
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
    public ResponseEntity<Void> authorize(@PathVariable CalendarProvider provider) { return ResponseEntity.status(302).location(URI.create(service.authorizationUrl(provider))).build(); }

    @GetMapping("/{provider}/callback")
    public ResponseEntity<Void> callback(@PathVariable CalendarProvider provider, @RequestParam String code, @RequestParam String state) {
        service.handleCallback(provider, code, state);
        return ResponseEntity.status(302).location(URI.create(frontendUrl + "/calendar-integrations?connected=" + provider.name().toLowerCase())).build();
    }

    @PostMapping("/{provider}/sync")
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
    public ResponseEntity<Map<String, Object>> sync(@PathVariable CalendarProvider provider) { return ResponseEntity.ok(Map.of("provider", provider, "changed", service.sync(provider))); }

    @PostMapping("/{provider}/disconnect")
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
    public ResponseEntity<Void> disconnect(@PathVariable CalendarProvider provider) { service.disconnect(provider); return ResponseEntity.noContent().build(); }
}
