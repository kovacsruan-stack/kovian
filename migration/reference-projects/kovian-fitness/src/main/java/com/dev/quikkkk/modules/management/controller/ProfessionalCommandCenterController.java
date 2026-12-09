package com.dev.quikkkk.modules.management.controller;
import com.dev.quikkkk.modules.management.service.ProfessionalCommandCenterService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;

@RestController @RequestMapping("/api/v1/professional/command-center") @RequiredArgsConstructor
public class ProfessionalCommandCenterController {
 private final ProfessionalCommandCenterService service;
 @GetMapping
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public ResponseEntity<ProfessionalCommandCenterService.CommandCenterSummary> summary(Authentication authentication){
  return ResponseEntity.ok(service.getSummary(authentication.getName()));
 }

 @GetMapping("/follow-ups")
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public ResponseEntity<Page<ProfessionalCommandCenterService.FollowUpItem>> followUps(
   Authentication authentication,
   @RequestParam(required=false) String status,
   @RequestParam(required=false) String priority,
   @RequestParam(required=false) String search,
   @RequestParam(defaultValue="0") int page,
   @RequestParam(defaultValue="20") int size) {
  return ResponseEntity.ok(service.getFollowUps(authentication.getName(),status,priority,search,page,size));
 }
}
