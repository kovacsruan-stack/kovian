package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.ContentCommerceManagementService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/content-management")
public class ContentCommerceManagementController {
 private final ContentCommerceManagementService service;
 public ContentCommerceManagementController(ContentCommerceManagementService service){this.service=service;}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'VIEW_CONTENT')")
 @GetMapping("/dashboard")
 public Map<String,Object> dashboard(@AuthenticationPrincipal UserPrincipal p){return service.dashboard(p);}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_CONTENT')")
 @PostMapping("/products")
 public Map<String,Object> product(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> body){return service.createProduct(p,body);}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_CONTENT')")
 @PostMapping("/courses")
 public Map<String,Object> course(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> body){return service.createCourse(p,body);}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_CONTENT')")
 @PostMapping("/courses/{courseId}/lessons")
 public Map<String,Object> lesson(@AuthenticationPrincipal UserPrincipal p,@PathVariable String courseId,@RequestBody Map<String,Object> body){return service.createLesson(p,courseId,body);}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_CONTENT')")
 @PatchMapping("/courses/{courseId}/publish")
 public Map<String,Object> publishCourse(@AuthenticationPrincipal UserPrincipal p,@PathVariable String courseId,@RequestParam boolean published){return service.publishCourse(p,courseId,published);}

 @PreAuthorize("@teamPermissionPolicy.has(principal, 'MANAGE_CONTENT')")
 @PatchMapping("/lessons/{lessonId}/publish")
 public Map<String,Object> publishLesson(@AuthenticationPrincipal UserPrincipal p,@PathVariable String lessonId,@RequestParam boolean published){return service.publishLesson(p,lessonId,published);}
}
