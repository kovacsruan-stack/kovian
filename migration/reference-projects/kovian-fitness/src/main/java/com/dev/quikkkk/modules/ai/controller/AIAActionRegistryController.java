package com.dev.quikkkk.modules.ai.controller;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.ai.service.AIAActionRegistryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/v1/ai/students/{clientId}/actions") @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
public class AIAActionRegistryController {
 private final AIAActionRegistryService service;
 public AIAActionRegistryController(AIAActionRegistryService service){this.service=service;}
 @PostMapping("/preview") public Map<String,Object> preview(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId,@RequestBody Map<String,Object> b){return service.preview(p,clientId,(String)b.get("reviewId"),(String)b.get("actionType"),(String)b.get("payload"),(String)b.get("preview"));}
 @GetMapping("/catalog") public Map<String,Object> catalog(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId){return service.catalog(p,clientId);}
 @GetMapping public List<Map<String,Object>> list(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId,@RequestParam(required=false) String status){return service.list(p,clientId,status);}
 @GetMapping("/{actionId}/audit") public List<Map<String,Object>> audit(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId,@PathVariable String actionId){return service.audit(p,clientId,actionId);}
 @PostMapping("/{actionId}/execute") public Map<String,Object> execute(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId,@PathVariable String actionId){return service.execute(p,clientId,actionId);}
 @PostMapping("/{actionId}/rollback") public Map<String,Object> rollback(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId,@PathVariable String actionId){return service.rollback(p,clientId,actionId);}
}
