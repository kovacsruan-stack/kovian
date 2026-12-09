package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.enums.ErrorCode;
import com.dev.quikkkk.core.exception.BusinessException;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.InventoryOperationsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryOperationsController{
 private final InventoryOperationsService service;
 public InventoryOperationsController(InventoryOperationsService service){this.service=service;}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'VIEW_INVENTORY')")
 @GetMapping("/products")
 public List<Map<String,Object>> products(@AuthenticationPrincipal UserPrincipal p){return service.products(p);}
 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_INVENTORY')")
 @PostMapping("/products")
 public Map<String,Object> create(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> b){Object min=b.get("minimumQuantity"),price=b.get("unitPrice");if(!(min instanceof Number mn)||!(price instanceof Number pn))throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);return service.createProduct(p,(String)b.get("name"),(String)b.get("sku"),mn.intValue(),new java.math.BigDecimal(pn.toString()));}
 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_INVENTORY')")
 @PatchMapping("/products/{productId}")
 public Map<String,Object> update(@AuthenticationPrincipal UserPrincipal p,@PathVariable String productId,@RequestBody Map<String,Object> b){Object min=b.get("minimumQuantity"),price=b.get("unitPrice");if(!(min instanceof Number mn)||!(price instanceof Number pn))throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);return service.updateProduct(p,productId,(String)b.get("name"),(String)b.get("sku"),mn.intValue(),new java.math.BigDecimal(pn.toString()),(Boolean)b.get("active"));}
 @PreAuthorize("@teamPermissionPolicy.has(principal, 'VIEW_INVENTORY')")
 @GetMapping("/dashboard")
 public Map<String,Object> dashboard(@AuthenticationPrincipal UserPrincipal p){return service.dashboard(p);}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_INVENTORY')")
 @PostMapping("/products/{productId}/movements")
 public Map<String,Object> move(@AuthenticationPrincipal UserPrincipal p,@PathVariable String productId,@RequestBody Map<String,Object> body){
  Object q=body.get("quantity"); if(!(q instanceof Number n))throw new BusinessException(ErrorCode.EXPANSION_INVALID_REQUEST);
  return service.move(p,productId,n.intValue(),(String)body.get("movementType"),(String)body.get("referenceId"));
 }

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'VIEW_INVENTORY')")
 @GetMapping("/products/{productId}/movements")
 public List<Map<String,Object>> movements(@AuthenticationPrincipal UserPrincipal p,@PathVariable String productId,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="25")int size){
  return service.movements(p,productId,page,size);
 }
}
