package com.dev.quikkkk.modules.learninghub.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.contenthub.service.ContentHubService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController @RequestMapping("/api/v1/learning-hub") @RequiredArgsConstructor
public class LearningHubController {
 private final ContentHubService s;
 @GetMapping("/catalog") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> catalog(@AuthenticationPrincipal UserPrincipal p){return ResponseEntity.ok(s.catalog(p));}
 @GetMapping("/mine") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> mine(@AuthenticationPrincipal UserPrincipal p){return ResponseEntity.ok(s.mine(p));}
 @GetMapping("/courses/{id}") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> course(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id){return ResponseEntity.ok(s.course(p,id));}
 @PostMapping("/lessons/{id}/complete") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> complete(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id){return ResponseEntity.ok(s.complete(p,id));}
 @PostMapping("/courses") @PreAuthorize("hasRole('TRAINER')") public ResponseEntity<?> createCourse(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object>b){return ResponseEntity.ok(s.createCourse(p,b));}
 @PatchMapping("/courses/{id}/publish") @PreAuthorize("hasRole('TRAINER')") public ResponseEntity<?> publishCourse(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id,@RequestParam boolean value){return ResponseEntity.ok(s.publishCourse(p,id,value));}
 @PostMapping("/tracks") @PreAuthorize("hasRole('TRAINER')") public ResponseEntity<?> createTrack(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object>b){return ResponseEntity.ok(s.createTrack(p,b));}
 @PostMapping("/tracks/{trackId}/courses/{courseId}") @PreAuthorize("hasRole('TRAINER')") public ResponseEntity<?> addCourseToTrack(@AuthenticationPrincipal UserPrincipal p,@PathVariable String trackId,@PathVariable String courseId,@RequestParam(defaultValue="1") int position){return ResponseEntity.ok(s.addCourseToTrack(p,trackId,courseId,position));}
 @PostMapping("/courses/{id}/modules") @PreAuthorize("hasRole('TRAINER')") public ResponseEntity<?> createModule(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id,@RequestBody Map<String,Object>b){return ResponseEntity.ok(s.createModule(p,id,b));}
 @PostMapping("/modules/{id}/lessons") @PreAuthorize("hasRole('TRAINER')") public ResponseEntity<?> createLesson(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id,@RequestBody Map<String,Object>b){return ResponseEntity.ok(s.createLesson(p,id,b));}
 @PatchMapping("/lessons/{id}/publish") @PreAuthorize("hasRole('TRAINER')") public ResponseEntity<?> publishLesson(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id,@RequestParam boolean value){return ResponseEntity.ok(s.publishLesson(p,id,value));}
}