package com.dev.quikkkk.modules.nutrition.controller;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.nutrition.service.FoodSubstitutionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api/v1/nutrition/substitutions")
@PreAuthorize("hasAnyRole('TRAINER','ADMIN','CLIENT')")
public class FoodSubstitutionController {
 private final FoodSubstitutionService service;
 public FoodSubstitutionController(FoodSubstitutionService service){this.service=service;}
 @GetMapping("/students/{clientId}/foods/{foodId}")
 public List<Map<String,Object>> suggest(@AuthenticationPrincipal UserPrincipal p,@PathVariable String clientId,@PathVariable String foodId,@RequestParam(required=false) String objective,@RequestParam(required=false) String restriction,@RequestParam(defaultValue="8") int limit){return service.suggest(p,clientId,foodId,objective,restriction,limit);}
}
