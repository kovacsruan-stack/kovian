package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.CommunityEngagementService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/community")
public class CommunityEngagementController {
    private final CommunityEngagementService service;
    public CommunityEngagementController(CommunityEngagementService service){this.service=service;}

    @GetMapping("/feed")
    public List<Map<String,Object>> feed(@AuthenticationPrincipal UserPrincipal p,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
        return service.feed(p,page,size);
    }

    @PostMapping("/posts/{postId}/comments")
    public Map<String,Object> comment(@AuthenticationPrincipal UserPrincipal p,@PathVariable String postId,@RequestBody Map<String,String> body){
        return service.comment(p,postId,body.get("content"));
    }

    @PostMapping("/posts/{postId}/reactions")
    public Map<String,Object> react(@AuthenticationPrincipal UserPrincipal p,@PathVariable String postId,@RequestBody Map<String,String> body){
        return service.react(p,postId,body.get("reactionType"));
    }

    @PostMapping("/challenges/{challengeId}/join")
    public Map<String,Object> join(@AuthenticationPrincipal UserPrincipal p,@PathVariable String challengeId){
        return service.joinChallenge(p,challengeId);
    }

    @PatchMapping("/challenge-participants/{participantId}/progress")
    public Map<String,Object> progress(@AuthenticationPrincipal UserPrincipal p,@PathVariable String participantId,@RequestBody Map<String,Object> body){
        Object value=body.get("progress");
        if(!(value instanceof Number n)) throw new com.dev.quikkkk.core.exception.BusinessException(com.dev.quikkkk.core.enums.ErrorCode.EXPANSION_INVALID_REQUEST);
        return service.updateChallengeProgress(p,participantId,n.doubleValue());
    }

    @GetMapping("/gamification")
    public Map<String,Object> gamification(@AuthenticationPrincipal UserPrincipal p){ return service.gamification(p); }
}
