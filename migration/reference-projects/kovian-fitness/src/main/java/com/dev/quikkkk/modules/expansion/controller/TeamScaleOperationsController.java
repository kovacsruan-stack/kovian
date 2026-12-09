package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.TeamScaleOperationsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.*;

@RestController @RequestMapping("/api/v1/team/scale")
public class TeamScaleOperationsController {
 private final TeamScaleOperationsService s;
 public TeamScaleOperationsController(TeamScaleOperationsService s){this.s=s;}

 @GetMapping("/overview") public Map<String,Object> overview(@AuthenticationPrincipal UserPrincipal p){return s.overview(p);}
 @PutMapping("/members/{id}/capacity") public Map<String,Object> capacity(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id,@RequestBody Map<String,Object>b){
  return s.setCapacity(p,id,intValue(b,"maxActiveClients",30),intValue(b,"maxSessionsWeek",40),intValue(b,"maxQueueItems",20));
 }
 @PostMapping("/queue") public Map<String,Object> enqueue(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object>b){
  return s.enqueue(p,(String)b.get("clientId"),(String)b.get("memberId"),(String)b.get("queueType"),intValue(b,"priority",3),(String)b.get("reason"),(String)b.get("dueAt"));
 }
 @PatchMapping("/queue/{id}/assign") public Map<String,Object> assign(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id,@RequestBody Map<String,String>b){return s.assignQueue(p,id,b.get("memberId"));}
 @PatchMapping("/queue/{id}/resolve") public Map<String,Object> resolve(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id){return s.resolveQueue(p,id);}
 @PostMapping("/delegations") public Map<String,Object> delegate(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,String>b){return s.delegate(p,b.get("fromMemberId"),b.get("toMemberId"),b.get("permission"),b.get("startsAt"),b.get("endsAt"),b.get("reason"));}
 @PatchMapping("/delegations/{id}/revoke") public void revoke(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id){s.revokeDelegation(p,id);}
 @PostMapping("/goals") public Map<String,Object> goal(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object>b){Object t=b.get("targetValue");if(!(t instanceof Number n))throw new IllegalArgumentException("targetValue");return s.createGoal(p,(String)b.get("memberId"),(String)b.get("metricKey"),BigDecimal.valueOf(n.doubleValue()),(String)b.get("periodStart"),(String)b.get("periodEnd"));}
 @GetMapping("/goals") public List<Map<String,Object>> goals(@AuthenticationPrincipal UserPrincipal p){return s.goals(p);}
 @GetMapping("/queue") public List<Map<String,Object>> queue(@AuthenticationPrincipal UserPrincipal p){return s.queue(p);}
 @GetMapping("/audit") public List<Map<String,Object>> audit(@AuthenticationPrincipal UserPrincipal p,@RequestParam(defaultValue="100") int limit){return s.audit(p,limit);}
 @GetMapping("/delegations") public List<Map<String,Object>> delegations(@AuthenticationPrincipal UserPrincipal p){return s.delegations(p);}
 private int intValue(Map<String,Object>b,String k,int d){Object v=b.get(k);return v instanceof Number n?n.intValue():d;}
}