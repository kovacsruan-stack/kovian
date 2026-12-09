package com.dev.quikkkk.modules.nutrition.controller;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.nutrition.service.FoodSubstitutionAdminService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api/v1/admin/nutrition/substitutions")
@PreAuthorize("hasRole('ADMIN')")
public class FoodSubstitutionAdminController {
 private final FoodSubstitutionAdminService service;
 public FoodSubstitutionAdminController(FoodSubstitutionAdminService service){this.service=service;}
 @PutMapping("/foods/{foodId}/profile") public Map<String,Object> profile(@AuthenticationPrincipal UserPrincipal p,@PathVariable String foodId,@RequestBody Map<String,Object> r){return service.profile(p,foodId,r);}
 @PostMapping("/rules") public Map<String,Object> rule(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> r){return service.rule(p,r);}
}