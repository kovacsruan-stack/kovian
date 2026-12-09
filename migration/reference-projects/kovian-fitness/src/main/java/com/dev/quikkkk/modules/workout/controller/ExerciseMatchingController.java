package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.response.ExerciseMatchResponse;
import com.dev.quikkkk.modules.workout.service.ExerciseMatchingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/exercises/matches")
@RequiredArgsConstructor
public class ExerciseMatchingController {
    private final ExerciseMatchingService service;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<List<ExerciseMatchResponse>> findMatches(
            @RequestParam String name,
            @RequestParam(required = false) String muscle,
            @RequestParam(required = false) String equipment,
            @RequestParam(defaultValue = "8") int limit) {
        return ResponseEntity.ok(service.findMatches(name, muscle, equipment, Math.min(Math.max(limit, 1), 20)));
    }
}