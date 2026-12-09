package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.PublicAcquisitionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/public")
public class PublicAcquisitionController {
 private final PublicAcquisitionService service;
 public PublicAcquisitionController(PublicAcquisitionService service){this.service=service;}

 @GetMapping("/trainers/{slug}")
 public Map<String,Object> profile(@PathVariable String slug){return service.publicProfile(slug);}

 @PostMapping("/trainers/{slug}/leads")
 public Map<String,Object> lead(@PathVariable String slug,@RequestBody Map<String,Object> body){
  return service.captureLead(slug,(String)body.get("name"),(String)body.get("email"),(String)body.get("phone"),
   (String)body.get("source"),(String)body.get("notes"));
 }

 @PutMapping("/trainer-profile")
 @PreAuthorize("hasRole('TRAINER')")
 public Map<String,Object> update(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> body){
  return service.upsertProfile(p,body);
 }
}
