package com.dev.quikkkk.modules.wearable.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.wearable.service.WearableIntegrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/wearables")
@RequiredArgsConstructor
public class WearableIntegrationController {
    private final WearableIntegrationService service;

    @GetMapping("/connections/me")
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
    public ResponseEntity<?> connections(@AuthenticationPrincipal UserPrincipal principal) {
        String clientId = service.clientIdForPrincipal(principal);
        return ResponseEntity.ok(service.connections(principal, clientId));
    }

    @GetMapping("/connections/client/{clientId}")
    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    public ResponseEntity<?> clientConnections(@AuthenticationPrincipal UserPrincipal principal, @PathVariable String clientId) {
        return ResponseEntity.ok(service.connections(principal, clientId));
    }

    @PostMapping("/connections/me/{provider}/connect")
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
    public ResponseEntity<?> connect(@AuthenticationPrincipal UserPrincipal principal, @PathVariable String provider,
                                     @RequestParam(defaultValue = "false") boolean consentGranted) {
        String clientId = service.clientIdForPrincipal(principal);
        return ResponseEntity.ok(service.connect(principal, clientId, provider, consentGranted));
    }

    @PostMapping("/connections/me/{provider}/disconnect")
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
    public ResponseEntity<Void> disconnect(@AuthenticationPrincipal UserPrincipal principal, @PathVariable String provider) {
        String clientId = service.clientIdForPrincipal(principal);
        service.disconnect(principal, clientId, provider);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/sync/me/{provider}")
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
    public ResponseEntity<?> sync(@AuthenticationPrincipal UserPrincipal principal, @PathVariable String provider) {
        String clientId = service.clientIdForPrincipal(principal);
        return ResponseEntity.ok(service.sync(principal, clientId, provider));
    }

    @PostMapping("/samples/me")
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
    public ResponseEntity<?> ingest(@AuthenticationPrincipal UserPrincipal principal, @RequestBody Map<String,Object> payload) {
        String clientId = service.clientIdForPrincipal(principal);
        return ResponseEntity.ok(service.ingest(principal, clientId, payload));
    }

    @GetMapping("/summary/me")
    @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
    public ResponseEntity<?> summary(@AuthenticationPrincipal UserPrincipal principal, @RequestParam(defaultValue="30") int days) {
        String clientId = service.clientIdForPrincipal(principal);
        return ResponseEntity.ok(service.summary(principal, clientId, days));
    }

    @GetMapping("/summary/client/{clientId}")
    @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
    public ResponseEntity<?> clientSummary(@AuthenticationPrincipal UserPrincipal principal, @PathVariable String clientId,
                                            @RequestParam(defaultValue="30") int days) {
        return ResponseEntity.ok(service.summary(principal, clientId, days));
    }
}
