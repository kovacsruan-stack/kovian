package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.PlatformExpansionService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/platform")
@PreAuthorize("hasRole('ADMIN')")
public class PlatformExpansionController {
    private final PlatformExpansionService service;
    public PlatformExpansionController(PlatformExpansionService service){this.service=service;}

    @GetMapping("/{resource}")
    public List<Map<String,Object>> list(@PathVariable String resource,@AuthenticationPrincipal UserPrincipal principal,
                                         @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="25") int size){
        return service.list(resource,principal,page,size);
    }

    @PostMapping("/{resource}")
    public Map<String,Object> create(@PathVariable String resource,@AuthenticationPrincipal UserPrincipal principal,
                                     @RequestBody Map<String,Object> body){
        return service.create(resource,principal,body);
    }

    @PatchMapping("/{resource}/{id}")
    public Map<String,Object> update(@PathVariable String resource,@PathVariable String id,@AuthenticationPrincipal UserPrincipal principal,
                                     @RequestBody Map<String,Object> body){
        return service.update(resource,id,principal,body);
    }

    @DeleteMapping("/{resource}/{id}")
    public void delete(@PathVariable String resource,@PathVariable String id,@AuthenticationPrincipal UserPrincipal principal){
        service.delete(resource,id,principal);
    }
}