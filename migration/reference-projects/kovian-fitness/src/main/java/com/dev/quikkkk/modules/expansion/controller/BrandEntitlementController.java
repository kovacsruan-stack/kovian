package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.BrandEntitlementService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/branding/entitlements")
@RequiredArgsConstructor
public class BrandEntitlementController {
 private final BrandEntitlementService service;

 @GetMapping("/me")
 public Map<String,Object> current(@AuthenticationPrincipal UserPrincipal p){return service.current(p);}

 @PutMapping("/admin")
 public Map<String,Object> assign(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,String> body){
  return service.assign(p,body.get("businessUnitId"),body.get("planCode"),body.get("status"));
 }
}
