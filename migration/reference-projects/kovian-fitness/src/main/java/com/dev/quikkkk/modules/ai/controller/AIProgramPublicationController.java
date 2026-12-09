package com.dev.quikkkk.modules.ai.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.ai.service.AIProgramPublicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ai/programs")
@PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
public class AIProgramPublicationController {
 private final AIProgramPublicationService service;

 @GetMapping("/{reviewId}/safety")
 public ResponseEntity<Map<String,Object>> safety(@AuthenticationPrincipal UserPrincipal principal,@PathVariable String reviewId){
  return ResponseEntity.ok(service.safetySnapshot(principal,reviewId));
 }

 @PostMapping("/{reviewId}/publish")
 public ResponseEntity<Map<String,Object>> publish(
     @AuthenticationPrincipal UserPrincipal principal,
     @PathVariable String reviewId) {
  return ResponseEntity.ok(service.publish(principal,reviewId));
 }
}
