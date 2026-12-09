package com.dev.quikkkk.modules.management.controller;
import com.dev.quikkkk.modules.management.entity.ProfessionalAutomationRuleVersion;
import com.dev.quikkkk.modules.management.service.ProfessionalAutomationRuleVersionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/v1/professional/automations/rules") @RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ProfessionalAutomationRuleVersionController {
 private final ProfessionalAutomationRuleVersionService service;
 @GetMapping("/{ruleId}/versions") public ResponseEntity<List<ProfessionalAutomationRuleVersion>> list(@PathVariable String ruleId){return ResponseEntity.ok(service.list(ruleId));}
 @PostMapping("/{ruleId}/versions") public ResponseEntity<ProfessionalAutomationRuleVersion> draft(@PathVariable String ruleId,@RequestParam(required=false) String changeNote){return ResponseEntity.ok(service.createDraft(ruleId,changeNote));}
 @PostMapping("/versions/{versionId}/approve") public ResponseEntity<ProfessionalAutomationRuleVersion> approve(@PathVariable String versionId){return ResponseEntity.ok(service.approve(versionId));}
 @PostMapping("/versions/{versionId}/publish") public ResponseEntity<ProfessionalAutomationRuleVersion> publish(@PathVariable String versionId){return ResponseEntity.ok(service.publish(versionId));}
 @PostMapping("/{ruleId}/versions/{versionNumber}/rollback") public ResponseEntity<ProfessionalAutomationRuleVersion> rollback(@PathVariable String ruleId,@PathVariable int versionNumber){return ResponseEntity.ok(service.rollback(ruleId,versionNumber));}
}