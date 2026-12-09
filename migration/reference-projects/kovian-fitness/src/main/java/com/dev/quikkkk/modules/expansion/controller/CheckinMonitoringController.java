package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.CheckinMonitoringService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/checkins")
public class CheckinMonitoringController{
 private final CheckinMonitoringService service;
 public CheckinMonitoringController(CheckinMonitoringService service){this.service=service;}

 @PostMapping
 public Map<String,Object> submit(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> b){
  return service.submit(p,num(b.get("mood")),num(b.get("energy")),num(b.get("sleepQuality")),num(b.get("soreness")),num(b.get("stress")),(String)b.get("notes"));
 }
 @GetMapping("/dashboard")
 public Map<String,Object> dashboard(@AuthenticationPrincipal UserPrincipal p,@RequestParam(defaultValue="30")int days){return service.dashboard(p,days);}
 @PatchMapping("/alerts/{alertId}/resolve")
 public Map<String,Object> resolve(@AuthenticationPrincipal UserPrincipal p,@PathVariable String alertId){return service.resolveAlert(p,alertId);}
 private Integer num(Object x){return x instanceof Number n?n.intValue():null;}
}
