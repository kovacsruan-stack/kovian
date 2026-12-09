package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.CustomDomainService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/branding/domain")
@RequiredArgsConstructor
public class CustomDomainController {
 private final CustomDomainService service;

 @GetMapping
 public Map<String,Object> current(@AuthenticationPrincipal UserPrincipal p){return service.current(p);}

 @PutMapping
 public Map<String,Object> save(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,String> body){return service.save(p,body.get("hostname"));}
}
