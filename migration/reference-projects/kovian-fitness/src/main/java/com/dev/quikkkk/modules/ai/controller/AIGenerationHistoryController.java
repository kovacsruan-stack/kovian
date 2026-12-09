package com.dev.quikkkk.modules.ai.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.ai.service.AIGenerationHistoryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai/history")
@PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
public class AIGenerationHistoryController{
 private final AIGenerationHistoryService service;
 public AIGenerationHistoryController(AIGenerationHistoryService service){this.service=service;}
 @GetMapping public List<Map<String,Object>> list(@AuthenticationPrincipal UserPrincipal p,@RequestParam(defaultValue="30") int limit){return service.list(p,limit);}
 @PatchMapping("/{id}/review") public Map<String,Object> review(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id,@RequestParam(defaultValue="true") boolean reviewed,@RequestParam(required=false) String appliedPlanId){return service.review(p,id,reviewed,appliedPlanId);}
}
