package com.dev.quikkkk.modules.assessment.controller;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.assessment.service.AssessmentProtocolService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api/v1/assessments/protocols")
public class AssessmentProtocolController {
 private final AssessmentProtocolService service;
 public AssessmentProtocolController(AssessmentProtocolService service){this.service=service;}
 @GetMapping @PreAuthorize("hasAnyRole('TRAINER','ADMIN')") public List<Map<String,Object>> list(@AuthenticationPrincipal UserPrincipal p){return service.list(p);}
 @PostMapping @PreAuthorize("hasAnyRole('TRAINER','ADMIN')") public Map<String,Object> create(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> r){return service.create(p,r);}
 @PostMapping("/{protocolId}/tests") @PreAuthorize("hasAnyRole('TRAINER','ADMIN')") public Map<String,Object> addTest(@AuthenticationPrincipal UserPrincipal p,@PathVariable String protocolId,@RequestBody Map<String,Object> r){return service.addTest(p,protocolId,r);}
 @GetMapping("/{protocolId}/tests") @PreAuthorize("hasAnyRole('TRAINER','ADMIN')") public List<Map<String,Object>> tests(@AuthenticationPrincipal UserPrincipal p,@PathVariable String protocolId){return service.tests(p,protocolId);}
 @PostMapping("/{protocolId}/tests/{testId}/results/{clientId}") @PreAuthorize("hasAnyRole('TRAINER','ADMIN')") public Map<String,Object> result(@AuthenticationPrincipal UserPrincipal p,@PathVariable String protocolId,@PathVariable String testId,@PathVariable String clientId,@RequestParam(required=false) String assessmentId,@RequestBody Map<String,Object> r){return service.record(p,clientId,protocolId,testId,assessmentId,r);}
 @GetMapping("/clients/{clientId}/results") @PreAuthorize("hasAnyRole('TRAINER','ADMIN','CLIENT')") public List<Map<String,Object>> history(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId){return service.history(p,clientId);}
}