package com.dev.quikkkk.modules.expansion.controller;
import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.OperationsCommandCenterService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/v1/operations") @RequiredArgsConstructor
public class OperationsCommandCenterController {
 private final OperationsCommandCenterService service;
 @GetMapping("/home") @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
 public Map<String,Object> home(@AuthenticationPrincipal UserPrincipal p){return service.trainerHome(p);}
}
