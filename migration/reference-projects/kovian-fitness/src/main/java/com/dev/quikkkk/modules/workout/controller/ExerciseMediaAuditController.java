package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.response.ExerciseMediaAuditResponse;
import com.dev.quikkkk.modules.workout.service.ExerciseMediaAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/exercises/media-audit")
@RequiredArgsConstructor
public class ExerciseMediaAuditController {
    private final ExerciseMediaAuditService service;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<ExerciseMediaAuditResponse> audit() {
        return ResponseEntity.ok(service.audit());
    }
}