package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.RunningPerformanceService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/v1/running")
public class RunningPerformanceController{
 private final RunningPerformanceService service;
 public RunningPerformanceController(RunningPerformanceService service){this.service=service;}

 @GetMapping("/overview")
 public Map<String,Object> overview(@AuthenticationPrincipal UserPrincipal p){return service.overview(p);}

 @GetMapping("/performance")
 public List<Map<String,Object>> performance(@AuthenticationPrincipal UserPrincipal p){return service.performance(p);}

 @PatchMapping("/sessions/{sessionId}/complete")
 public Map<String,Object> complete(@AuthenticationPrincipal UserPrincipal p,@PathVariable String sessionId,@RequestBody Map<String,Object> body){
  Object d=body.get("distanceKm"), t=body.get("durationSeconds"), r=body.get("rpe");
  BigDecimal distance=d instanceof Number n?BigDecimal.valueOf(n.doubleValue()):null;
  Integer duration=t instanceof Number n?n.intValue():null;
  Integer rpe=r instanceof Number n?n.intValue():null;
  return service.completeSession(p,sessionId,distance,duration,rpe,(String)body.get("notes"));
 }
}
