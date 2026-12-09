package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.TeamManagementService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/v1/team")
public class TeamManagementController{
 private final TeamManagementService service;
 public TeamManagementController(TeamManagementService service){this.service=service;}

 @GetMapping("/overview")
 public Map<String,Object> overview(@AuthenticationPrincipal UserPrincipal p){return service.overview(p);}

 @PostMapping("/roles")
 public Map<String,Object> role(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> b){
  return service.createRole(p,(String)b.get("roleName"),(Map<String,Object>)b.getOrDefault("permissions",Map.of()));
 }

 @PostMapping("/members")
 public Map<String,Object> member(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> b){
  Object rate=b.get("commissionRate");
  return service.addMember(p,(String)b.get("userId"),(String)b.get("roleId"),rate instanceof Number n?BigDecimal.valueOf(n.doubleValue()):null);
 }

 @PatchMapping("/members/{memberId}/role")
 public Map<String,Object> setRole(@AuthenticationPrincipal UserPrincipal p,@PathVariable String memberId,@RequestBody Map<String,String> b){
  return service.setMemberRole(p,memberId,b.get("roleId"));
 }

 @PostMapping("/members/{memberId}/commissions")
 public Map<String,Object> commission(@AuthenticationPrincipal UserPrincipal p,@PathVariable String memberId,@RequestBody Map<String,Object> b){
  Object base=b.get("baseAmount");
  if(!(base instanceof Number n))throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  return service.recordCommission(p,memberId,BigDecimal.valueOf(n.doubleValue()),(String)b.get("sourceType"),(String)b.get("sourceId"));
 }

 @PatchMapping("/commissions/{entryId}/pay")
 public Map<String,Object> pay(@AuthenticationPrincipal UserPrincipal p,@PathVariable String entryId){return service.payCommission(p,entryId);}

 @GetMapping("/commissions/pending")
 public Map<String,Object> pending(@AuthenticationPrincipal UserPrincipal p){return service.pendingCommissions(p);}

 @GetMapping("/permissions/{permission}")
 public Map<String,Object> permission(@AuthenticationPrincipal UserPrincipal p,@PathVariable String permission){return service.currentPermission(p,permission);}
}
