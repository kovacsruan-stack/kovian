package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.dto.response.ExerciseCatalogImportResponse;
import com.dev.quikkkk.modules.workout.service.ExerciseCatalogImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/exercises/import")
@RequiredArgsConstructor
public class ExerciseCatalogImportController {
    private final ExerciseCatalogImportService importService;

    @PostMapping("/public-catalog")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ExerciseCatalogImportResponse> importPublicCatalog() {
        return ResponseEntity.ok(importService.importPublicCatalog());
    }
}