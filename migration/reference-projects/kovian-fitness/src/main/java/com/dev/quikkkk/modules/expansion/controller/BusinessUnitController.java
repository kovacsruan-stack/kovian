package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.BusinessUnitService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/business-units")
public class BusinessUnitController{
 private final BusinessUnitService service;
 public BusinessUnitController(BusinessUnitService service){this.service=service;}
 @GetMapping public List<Map<String,Object>> list(@AuthenticationPrincipal UserPrincipal p){return service.list(p);}
 @GetMapping("/current") public Map<String,Object> current(@AuthenticationPrincipal UserPrincipal p,@RequestHeader(value="X-Business-Unit-Id",required=false) String id){return service.current(p,id);}
 @PostMapping public Map<String,Object> create(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> b){return service.create(p,(String)b.get("name"),(String)b.get("timezone"));}
 @PatchMapping("/{id}/active") public Map<String,Object> active(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id,@RequestBody Map<String,Object> b){Object v=b.get("active");return service.setActive(p,id,v instanceof Boolean x&&x);}
}
