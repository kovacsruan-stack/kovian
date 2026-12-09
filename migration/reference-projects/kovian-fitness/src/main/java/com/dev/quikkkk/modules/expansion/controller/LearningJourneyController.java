package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.LearningJourneyService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/learning")
@RequiredArgsConstructor
public class LearningJourneyController {
 private final LearningJourneyService service;

 @GetMapping("/catalog")
 @PreAuthorize("hasAnyRole('CLIENT','TRAINER','ADMIN')")
 public List<Map<String,Object>> catalog(@AuthenticationPrincipal UserPrincipal p,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
  return service.catalog(p,page,size);
 }

 @GetMapping("/courses/{courseId}")
 @PreAuthorize("isAuthenticated()")
 public Map<String,Object> course(@AuthenticationPrincipal UserPrincipal p,@PathVariable String courseId){
  return service.course(p,courseId);
 }

 @GetMapping("/me")
 @PreAuthorize("hasRole('CLIENT')")
 public List<Map<String,Object>> myLearning(@AuthenticationPrincipal UserPrincipal p){return service.myLearning(p);}

 @PostMapping("/lessons/{lessonId}/complete")
 @PreAuthorize("hasRole('CLIENT')")
 public Map<String,Object> completeLesson(@AuthenticationPrincipal UserPrincipal p,@PathVariable String lessonId){
  return service.completeLesson(p,lessonId);
 }
}
