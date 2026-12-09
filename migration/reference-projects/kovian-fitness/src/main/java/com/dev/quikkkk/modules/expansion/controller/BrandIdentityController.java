package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.BrandIdentityService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/branding")
@RequiredArgsConstructor
public class BrandIdentityController {
 private final BrandIdentityService service;
 @GetMapping("/me") public Map<String,Object> me(@AuthenticationPrincipal UserPrincipal p){return service.getOrCreate(p);}
 @PutMapping("/me") public Map<String,Object> save(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> body){return service.save(p,body);}
 @PostMapping("/me/ai-suggest") public Map<String,Object> suggest(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> body){return service.suggest(p,body);}
 @GetMapping("/public/platform") public Map<String,Object> publicPlatform(){return service.publicPlatform();}
 @GetMapping("/platform") public Map<String,Object> platform(@AuthenticationPrincipal UserPrincipal p){return service.platform(p);}
 @PutMapping("/platform") public Map<String,Object> savePlatform(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> body){return service.savePlatform(p,body);}
}