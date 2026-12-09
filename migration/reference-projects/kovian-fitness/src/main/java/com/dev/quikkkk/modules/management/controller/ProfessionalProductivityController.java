package com.dev.quikkkk.modules.management.controller;
import com.dev.quikkkk.modules.management.service.ProfessionalProductivityService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/professional/productivity") @RequiredArgsConstructor
public class ProfessionalProductivityController {
 private final ProfessionalProductivityService service;
 @GetMapping @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public ResponseEntity<ProfessionalProductivityService.ProductivitySummary> get(Authentication authentication){return ResponseEntity.ok(service.get(authentication.getName()));}
}
