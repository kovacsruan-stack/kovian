package com.dev.quikkkk.modules.ai.controller;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.ai.service.AIRecommendationApprovalService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/v1/ai/students/{clientId}/recommendations/review") @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
public class AIRecommendationApprovalController {
 private final AIRecommendationApprovalService service;
 public AIRecommendationApprovalController(AIRecommendationApprovalService service){this.service=service;}
 @PostMapping public Map<String,Object> create(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId,@RequestBody Map<String,Object> body){return service.create(p,clientId,(String)body.get("type"),(String)body.get("title"),(String)body.get("content"),(String)body.get("evidenceContext"),(String)body.get("generationId"));}
 @GetMapping public List<Map<String,Object>> list(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId,@RequestParam(required=false) String status){return service.list(p,clientId,status);}
 @PatchMapping("/{reviewId}") public Map<String,Object> review(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId,@PathVariable String reviewId,@RequestBody Map<String,Object> body){return service.review(p,reviewId,(String)body.get("status"),(String)body.get("note"));}
}
