package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.StudentExperienceService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/student-experience")
@RequiredArgsConstructor
public class StudentExperienceController {
 private final StudentExperienceService service;

 @GetMapping("/me")
 @PreAuthorize("hasRole('CLIENT')")
 public Map<String,Object> me(@AuthenticationPrincipal UserPrincipal p){
  return service.me(p);
 }

 @GetMapping("/home")
 @PreAuthorize("hasRole('CLIENT')")
 public Map<String,Object> home(@AuthenticationPrincipal UserPrincipal p){
  return service.home(p);
 }

 @GetMapping("/clients/{clientId}")
 @PreAuthorize("hasAnyRole('TRAINER','ADMIN')")
 public Map<String,Object> client(
   @AuthenticationPrincipal UserPrincipal p,
   @PathVariable String clientId){
  return service.client(p,clientId);
 }
}
