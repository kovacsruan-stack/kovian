package com.dev.quikkkk.modules.ai.controller;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.ai.dto.AIInsightResponse;
import com.dev.quikkkk.modules.ai.service.AIRecommendationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/v1/ai/students/{clientId}/recommendations") @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
public class AIRecommendationController {
 private final AIRecommendationService service;
 public AIRecommendationController(AIRecommendationService service){this.service=service;}
 @GetMapping("/context") public Map<String,Object> context(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId){return service.context(p,clientId);}
 @GetMapping("/signals") public List<Map<String,Object>> signals(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId){return service.deterministic(p,clientId);}
 @PostMapping("/generate") public AIInsightResponse generate(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId,@RequestParam(required=false) String focus){return service.recommend(p,clientId,focus);}
}
