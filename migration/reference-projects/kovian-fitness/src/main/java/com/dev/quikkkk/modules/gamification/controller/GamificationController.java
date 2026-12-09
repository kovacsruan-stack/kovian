package com.dev.quikkkk.modules.gamification.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.gamification.service.GamificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController @RequestMapping("/api/v1/gamification") @RequiredArgsConstructor
public class GamificationController {
 private final GamificationService service;
 @GetMapping("/me") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> me(@AuthenticationPrincipal UserPrincipal p){return ResponseEntity.ok(service.home(p));}
 @GetMapping("/events") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> events(@AuthenticationPrincipal UserPrincipal p,@RequestParam(defaultValue="30") int days){return ResponseEntity.ok(service.events(p,days));}
 @PostMapping("/events") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> event(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> b){return ResponseEntity.ok(service.recordEvent(p,(String)b.get("eventType"),(String)b.getOrDefault("source","APP"),(String)b.get("referenceId"),(Map<String,Object>)b.getOrDefault("metadata",Map.of())));}
 @PatchMapping("/privacy") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> privacy(@AuthenticationPrincipal UserPrincipal p,@RequestParam boolean optOut){return ResponseEntity.ok(service.setOptOut(p,optOut));}
 @GetMapping("/badges") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> badges(@AuthenticationPrincipal UserPrincipal p){return ResponseEntity.ok(service.badges(p));}
 @PostMapping("/challenges") @PreAuthorize("hasRole('TRAINER')") public ResponseEntity<?> createChallenge(@AuthenticationPrincipal UserPrincipal p,@RequestBody Map<String,Object> b){return ResponseEntity.ok(service.createChallenge(p,b));}
 @GetMapping("/challenges") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> challenges(@AuthenticationPrincipal UserPrincipal p){return ResponseEntity.ok(service.challenges(p));}
 @PostMapping("/challenges/{challengeId}/join") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> join(@AuthenticationPrincipal UserPrincipal p,@PathVariable String challengeId){return ResponseEntity.ok(service.joinChallenge(p,challengeId));}
 @GetMapping("/rewards") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> rewards(@AuthenticationPrincipal UserPrincipal p){return ResponseEntity.ok(service.rewards(p));}
 @PostMapping("/rewards/{rewardId}/claim") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> claimReward(@AuthenticationPrincipal UserPrincipal p,@PathVariable String rewardId){return ResponseEntity.ok(service.claimReward(p,rewardId));}
 @GetMapping("/leaderboard") @PreAuthorize("hasRole('CLIENT')") public ResponseEntity<?> leaderboard(@AuthenticationPrincipal UserPrincipal p,@RequestParam(defaultValue="20") int limit){return ResponseEntity.ok(service.leaderboard(p,limit));}
}