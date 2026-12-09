package com.dev.quikkkk.modules.workout.controller;
import com.dev.quikkkk.modules.workout.service.AdherenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1/trainer/adherence")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
public class AdherenceController {
 @GetMapping("/{clientId}") public ResponseEntity<AdherenceService.AdherenceResponse> get(@PathVariable String clientId,@RequestParam(defaultValue="28") int days){return ResponseEntity.ok(service.get(clientId,days));}
 private final AdherenceService service;
}