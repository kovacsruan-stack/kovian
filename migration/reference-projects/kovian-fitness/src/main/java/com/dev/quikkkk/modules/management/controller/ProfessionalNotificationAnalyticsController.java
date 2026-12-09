package com.dev.quikkkk.modules.management.controller;
import com.dev.quikkkk.modules.management.service.ProfessionalNotificationAnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/professional/notifications/analytics") @RequiredArgsConstructor
public class ProfessionalNotificationAnalyticsController {
 private final ProfessionalNotificationAnalyticsService service;
 @GetMapping @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public ResponseEntity<ProfessionalNotificationAnalyticsService.Analytics> get(Authentication auth,@RequestParam(defaultValue="30") int days){return ResponseEntity.ok(service.get(auth.getName(),days));}
}
