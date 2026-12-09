package com.dev.quikkkk.modules.expansion.controller;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.BrandIdentityService;
import com.dev.quikkkk.modules.expansion.service.BrandIdentityVersionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api/v1/branding/versions")
@RequiredArgsConstructor
public class BrandIdentityVersionController {
 private final BrandIdentityVersionService versions;
 @GetMapping @PreAuthorize("hasAnyRole('ADMIN','TRAINER')") public List<Map<String,Object>> list(@AuthenticationPrincipal UserPrincipal p){return versions.list(p);}
 @PostMapping("/snapshot") @PreAuthorize("hasAnyRole('ADMIN','TRAINER')") public void snapshot(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> body){versions.snapshot(p,body);}
 @PostMapping("/{id}/rollback") @PreAuthorize("hasAnyRole('ADMIN','TRAINER')") public Map<String,Object> rollback(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id){return rollbackAndRefresh(p,id);}
 private Map<String,Object> rollbackAndRefresh(UserPrincipal p,String id){return versions.rollback(p,id);}
}