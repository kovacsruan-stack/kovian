package com.dev.quikkkk.modules.management.controller;
import com.dev.quikkkk.modules.management.entity.ProfessionalAutomationRuleExperiment;
import com.dev.quikkkk.modules.management.service.ProfessionalAutomationExperimentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/v1/professional/automations/rules") @RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ProfessionalAutomationExperimentController {
 private final ProfessionalAutomationExperimentService service;
 @GetMapping("/{ruleId}/experiments") public ResponseEntity<List<ProfessionalAutomationRuleExperiment>> list(@PathVariable String ruleId){return ResponseEntity.ok(service.list(ruleId));}
 @PostMapping("/{ruleId}/experiments") public ResponseEntity<ProfessionalAutomationRuleExperiment> create(@PathVariable String ruleId,@RequestParam int versionNumber,@RequestParam String name,@RequestParam(defaultValue="SHADOW") String mode,@RequestParam(defaultValue="0") int allocationPercent,@RequestParam(required=false) String safetyGate,@RequestParam(required=false) String successMetric){return ResponseEntity.ok(service.create(ruleId,versionNumber,name,mode,allocationPercent,safetyGate,successMetric));}
 @PostMapping("/experiments/{id}/activate") public ResponseEntity<ProfessionalAutomationRuleExperiment> activate(@PathVariable String id){return ResponseEntity.ok(service.activate(id));}
 @PostMapping("/experiments/{id}/pause") public ResponseEntity<ProfessionalAutomationRuleExperiment> pause(@PathVariable String id){return ResponseEntity.ok(service.pause(id));}
 @PostMapping("/experiments/{id}/complete") public ResponseEntity<ProfessionalAutomationRuleExperiment> complete(@PathVariable String id,@RequestParam(required=false) String results){return ResponseEntity.ok(service.complete(id,results));}
}