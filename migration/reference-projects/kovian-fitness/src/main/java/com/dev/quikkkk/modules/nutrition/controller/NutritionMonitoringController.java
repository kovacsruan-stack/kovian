package com.dev.quikkkk.modules.nutrition.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.nutrition.service.NutritionMonitoringService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/nutrition/monitoring")
@RequiredArgsConstructor
public class NutritionMonitoringController {
 private final NutritionMonitoringService service;

 @GetMapping("/me")
 @PreAuthorize("hasRole('CLIENT')")
 public Map<String,Object> me(@AuthenticationPrincipal UserPrincipal p,@RequestParam(defaultValue="30") int days){
  return service.me(p,days);
 }

 @GetMapping("/client/{clientId}")
 @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
 public Map<String,Object> client(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId,@RequestParam(defaultValue="30") int days){
  return service.client(p,clientId,days);
 }
}
