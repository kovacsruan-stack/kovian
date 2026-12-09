package com.dev.quikkkk.modules.assessment.controller;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.assessment.service.AssessmentIntelligenceService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api/v1/ai/students/{clientId}/assessment-context")
@PreAuthorize("hasAnyRole('TRAINER','ADMIN','CLIENT')")
public class AssessmentIntelligenceController {
 private final AssessmentIntelligenceService service;
 public AssessmentIntelligenceController(AssessmentIntelligenceService service){this.service=service;}
 @GetMapping public Map<String,Object> context(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId){return service.build(p,clientId);}
}