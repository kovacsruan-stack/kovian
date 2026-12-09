package com.dev.quikkkk.modules.management.controller;
import com.dev.quikkkk.modules.management.service.ProfessionalOperationalIntelligenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequiredArgsConstructor
public class ProfessionalOperationalIntelligenceController {
 private final ProfessionalOperationalIntelligenceService service;

 @GetMapping("/api/v1/professional/operational/queue")
 @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<ProfessionalOperationalIntelligenceService.OperationalQueue> queue(@RequestParam(defaultValue="20") int limit){
  return ResponseEntity.ok(service.queue(limit));
 }

 @GetMapping("/api/v1/professional/operational/learning")
 @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<ProfessionalOperationalIntelligenceService.LearningAnalytics> learning(@RequestParam(defaultValue="90") int days){return ResponseEntity.ok(service.learning(days));}

 @GetMapping("/api/v1/professional/operational/effectiveness")
 @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<ProfessionalOperationalIntelligenceService.EffectivenessAnalytics> effectiveness(@RequestParam(defaultValue="30") int days){return ResponseEntity.ok(service.effectiveness(days));}

 @PostMapping("/api/v1/students/{clientId}/360/operational-recommendation")
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
 public ResponseEntity<ProfessionalOperationalIntelligenceService.OperationalRecommendation> generate(@PathVariable String clientId){
  return ResponseEntity.ok(service.generate(clientId));
 }

 @GetMapping("/api/v1/students/{clientId}/360/operational-recommendations")
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
 public ResponseEntity<List<ProfessionalOperationalIntelligenceService.OperationalRecommendation>> history(@PathVariable String clientId){
  return ResponseEntity.ok(service.history(clientId));
 }

 @PostMapping("/api/v1/students/{clientId}/360/operational-recommendations/{id}/feedback")
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
 public ResponseEntity<ProfessionalOperationalIntelligenceService.OperationalRecommendation> feedbackForClient(@PathVariable String clientId,@PathVariable String id,@RequestParam String feedback,@RequestParam(required=false) String note){return ResponseEntity.ok(service.feedbackForClient(clientId,id,feedback,note));}

 @PostMapping("/api/v1/professional/operational/recommendations/{id}/feedback")
 @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<ProfessionalOperationalIntelligenceService.OperationalRecommendation> feedback(@PathVariable String id,@RequestParam String feedback,@RequestParam(required=false) String note){
  return ResponseEntity.ok(service.feedback(id,feedback,note));
 }
}