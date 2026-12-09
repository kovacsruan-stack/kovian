package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.BusinessFinanceService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/v1/finance")
public class BusinessFinanceController{
 private final BusinessFinanceService service;
 public BusinessFinanceController(BusinessFinanceService service){this.service=service;}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'VIEW_FINANCE')")
 @GetMapping("/summary")
 public Map<String,Object> summary(@AuthenticationPrincipal UserPrincipal p,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){return service.summary(p,from,to);}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'VIEW_FINANCE')")
 @GetMapping("/cash-flow")
 public List<Map<String,Object>> cash(@AuthenticationPrincipal UserPrincipal p,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){return service.cashFlow(p,from,to);}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'VIEW_FINANCE')")
 @GetMapping("/dre")
 public List<Map<String,Object>> dre(@AuthenticationPrincipal UserPrincipal p,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate from,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate to){return service.dre(p,from,to);}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'VIEW_FINANCE')")
 @GetMapping("/accounts-payable")
 public List<Map<String,Object>> payable(@AuthenticationPrincipal UserPrincipal p,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="25")int size){return service.accountsPayable(p,page,size);}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_FINANCE')")
 @PostMapping("/expenses")
 public Map<String,Object> createExpense(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> b){
  Object amount=b.get("amount"); if(!(amount instanceof Number n))throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  LocalDate due=null; if(b.get("dueDate") instanceof String s&&!s.isBlank())try{due=LocalDate.parse(s);}catch(Exception e){throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);}
  return service.createExpense(p,(String)b.get("description"),(String)b.get("category"),new java.math.BigDecimal(n.toString()),due);
 }

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_FINANCE')")
 @PatchMapping("/expenses/{id}/pay")
 public Map<String,Object> pay(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id){return service.payExpense(p,id);}
}
