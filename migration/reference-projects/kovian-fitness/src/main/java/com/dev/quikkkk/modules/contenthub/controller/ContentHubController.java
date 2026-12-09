package com.dev.quikkkk.modules.contenthub.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.contenthub.service.ContentHubService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController @RequestMapping("/api/v1/content-hub") @RequiredArgsConstructor
public class ContentHubController {
 private final ContentHubService s;
 @GetMapping("/feed") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> feed(@AuthenticationPrincipal UserPrincipal p){return ResponseEntity.ok(s.feed(p));}
 @PostMapping("/posts") @PreAuthorize("hasRole('TRAINER')") public ResponseEntity<?> post(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object>b){return ResponseEntity.ok(s.createPost(p,b));}
 @PatchMapping("/posts/{id}/publish") @PreAuthorize("hasRole('TRAINER')") public ResponseEntity<?> publish(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id,@RequestParam boolean value){return ResponseEntity.ok(s.publishPost(p,id,value));}
 @GetMapping("/posts/{id}/comments") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> comments(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id){return ResponseEntity.ok(s.comments(p,id));}
 @PostMapping("/posts/{id}/comments") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> comment(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id,@RequestBody Map<String,Object>b){return ResponseEntity.ok(s.comment(p,id,(String)b.get("body")));}
 @GetMapping("/notifications") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> notifications(@AuthenticationPrincipal UserPrincipal p){return ResponseEntity.ok(s.notifications(p));}
 @PatchMapping("/notifications/{id}/read") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> read(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id){s.markNotification(p,id);return ResponseEntity.noContent().build();}
 @PatchMapping("/comments/{id}/moderate") @PreAuthorize("hasRole('TRAINER')") public ResponseEntity<?> moderate(@AuthenticationPrincipal UserPrincipal p,@PathVariable String id,@RequestBody Map<String,Object>b){s.moderateComment(p,id,String.valueOf(b.getOrDefault("action","HIDE")),String.valueOf(b.getOrDefault("reason","")));return ResponseEntity.noContent().build();}
 @GetMapping("/metrics") @PreAuthorize("hasRole('TRAINER')") public ResponseEntity<?> metrics(@AuthenticationPrincipal UserPrincipal p){return ResponseEntity.ok(s.metrics(p));}
}