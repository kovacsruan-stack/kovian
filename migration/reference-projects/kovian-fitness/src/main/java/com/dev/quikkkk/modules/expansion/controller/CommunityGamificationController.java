package com.dev.quikkkk.modules.expansion.controller;

import com.dev.quikkkk.core.security.UserPrincipal;
import com.dev.quikkkk.modules.expansion.service.CommunityGamificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/community")
@RequiredArgsConstructor
public class CommunityGamificationController {
    private final CommunityGamificationService service;

    @GetMapping("/home")
    @PreAuthorize("hasRole('CLIENT')")
    public Map<String,Object> home(@AuthenticationPrincipal UserPrincipal p) {
        return service.home(p);
    }

    @PostMapping("/gamification/checkins/{checkinId}")
    @PreAuthorize("hasRole('CLIENT')")
    public Map<String,Object> awardCheckin(@AuthenticationPrincipal UserPrincipal p,@PathVariable String checkinId) {
        return service.awardCheckin(p,checkinId);
    }
}
