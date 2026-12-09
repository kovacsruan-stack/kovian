package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.response.WaitlistResponse;
import com.dev.quikkkk.modules.workout.service.IWaitlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/sessions")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CLIENT')")
public class WaitlistController {
    private final IWaitlistService waitlistService;

    @PostMapping("/{session-id}/waitlist")
    public ResponseEntity<WaitlistResponse> joinWaitlist(@PathVariable("session-id") String sessionId) {
        return ResponseEntity.ok(waitlistService.joinWaitlist(sessionId));
    }

    @DeleteMapping("/{session-id}/waitlist")
    public ResponseEntity<Void> leaveWaitlist(@PathVariable("session-id") String sessionId) {
        waitlistService.leaveWaitlist(sessionId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/waitlist/mine")
    public ResponseEntity<List<WaitlistResponse>> getMyWaitlist() {
        return ResponseEntity.ok(waitlistService.getMyWaitlist());
    }
}
