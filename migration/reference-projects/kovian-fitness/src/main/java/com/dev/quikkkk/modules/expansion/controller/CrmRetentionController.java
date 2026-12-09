package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.CrmRetentionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/crm")
@PreAuthorize("hasRole('TRAINER')")
public class CrmRetentionController{
 private final CrmRetentionService service;
 public CrmRetentionController(CrmRetentionService service){this.service=service;}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'VIEW_CRM')")
 @GetMapping("/pipeline")
 public Map<String,Object> pipeline(@AuthenticationPrincipal UserPrincipal p){return service.pipeline(p);}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_CRM')")
 @PostMapping("/stages")
 public Map<String,Object> stage(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> b){
  String name=(String)b.get("name"); Number pos=(Number)b.get("position"),prob=(Number)b.get("probability");
  if(pos==null)throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  return service.createStage(p,name,pos.intValue(),prob==null?null:prob.doubleValue());
 }

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_CRM')")
 @PostMapping("/leads")
 public Map<String,Object> lead(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> b){
  String name=(String)b.get("name"); Number value=(Number)b.get("estimatedValue");
  return service.createLead(p,name,(String)b.get("email"),(String)b.get("phone"),(String)b.get("source"),
   value==null?null:value.doubleValue(),(String)b.get("nextActionAt"),(String)b.get("notes"));
 }

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_CRM')")
 @PatchMapping("/leads/{leadId}/stage/{stageId}")
 public Map<String,Object> move(@AuthenticationPrincipal UserPrincipal p,@PathVariable String leadId,@PathVariable String stageId){return service.moveLead(p,leadId,stageId);}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'VIEW_CRM')")
 @GetMapping("/leads/{leadId}/history")
 public List<Map<String,Object>> history(@AuthenticationPrincipal UserPrincipal p,@PathVariable String leadId){return service.leadHistory(p,leadId);}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'VIEW_CRM')")
 @GetMapping("/retention-alerts")
 public List<Map<String,Object>> alerts(@AuthenticationPrincipal UserPrincipal p,@RequestParam(defaultValue="true") boolean unresolved,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="25") int size){
  return service.retention(p,unresolved,page,size);
 }

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_CRM')")
 @PostMapping("/retention-alerts")
 public Map<String,Object> create(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> b){
  Object score=b.get("score"); Double s=score instanceof Number n?n.doubleValue():null;
  Object client=b.get("clientId"); Object type=b.get("alertType");
  if(!(client instanceof String)||((String)client).isBlank()||!(type instanceof String)||((String)type).isBlank())throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  return service.createAlert(p,(String)client,(String)type,(String)b.get("severity"),s,(String)b.get("reason"));
 }

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_CRM')")
 @PatchMapping("/retention-alerts/{alertId}/resolve")
 public Map<String,Object> resolve(@AuthenticationPrincipal UserPrincipal p,@PathVariable String alertId){return service.resolve(p,alertId);}
}
