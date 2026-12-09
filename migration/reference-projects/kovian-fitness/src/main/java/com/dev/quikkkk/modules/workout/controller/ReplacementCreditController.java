package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.response.ReplacementCreditResponse;
import com.dev.quikkkk.modules.workout.service.IReplacementCreditService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/replacement-credits")
@RequiredArgsConstructor
public class ReplacementCreditController {
    private final IReplacementCreditService replacementCreditService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<List<ReplacementCreditResponse>> getMyCredits() {
        return ResponseEntity.ok(replacementCreditService.getMyCredits());
    }

    @PostMapping("/{creditId}/use")
    @PreAuthorize("hasRole('CLIENT')")
    public ResponseEntity<ReplacementCreditResponse> useCredit(
            @PathVariable String creditId,
            @RequestParam String targetSessionId
    ) {
        return ResponseEntity.ok(replacementCreditService.useCredit(creditId, targetSessionId));
    }
}
