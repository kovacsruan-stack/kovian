package com.dev.quikkkk.modules.management.controller;
import com.dev.quikkkk.modules.management.entity.*;
import com.dev.quikkkk.modules.management.service.ProfessionalAutomationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/v1/professional/automations") @RequiredArgsConstructor
public class ProfessionalAutomationController {
 private final ProfessionalAutomationService service;
 @GetMapping("/rules") @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<List<ProfessionalAutomationRule>> rules(){return ResponseEntity.ok(service.rules());}
 @PatchMapping("/rules/{id}/active") @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<ProfessionalAutomationRule> setActive(@PathVariable String id,@RequestParam boolean active){return ResponseEntity.ok(service.setActive(id,active));}
 @GetMapping("/analytics") @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<ProfessionalAutomationService.AutomationAnalytics> analytics(@RequestParam(defaultValue="30") int days){return ResponseEntity.ok(service.analytics(days));}
 @GetMapping("/rules/{id}/audit") @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<List<ProfessionalAutomationRuleAudit>> audit(@PathVariable String id){return ResponseEntity.ok(service.audit(id));}
 @PostMapping("/rules") @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<ProfessionalAutomationRule> create(@RequestBody ProfessionalAutomationService.RuleRequest request){return ResponseEntity.ok(service.saveRule(request));}
 @PostMapping("/clients/{clientId}/preview")
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
 public ResponseEntity<ProfessionalAutomationService.RulePreview> preview(@PathVariable String clientId,@RequestBody ProfessionalAutomationService.RuleRequest request){return ResponseEntity.ok(service.preview(clientId,request));}
 @GetMapping("/clients/{clientId}/history") @PreAuthorize("hasAnyRole('ADMIN','TRAINER') && @trainerClientAccessPolicy.hasAccess(principal, #clientId)")
 public ResponseEntity<Page<ProfessionalAutomationExecution>> history(@PathVariable String clientId,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="30") int size){return ResponseEntity.ok(service.history(clientId,page,size));}
}