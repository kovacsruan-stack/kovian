package com.dev.quikkkk.modules.workout.controller;

import com.dev.quikkkk.modules.workout.service.ExercisePtBrCatalogMigrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/exercises/localization")
@RequiredArgsConstructor
public class ExercisePtBrCatalogMigrationController {
    private final ExercisePtBrCatalogMigrationService service;

    @PostMapping("/pt-br")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> localizePtBr() {
        int updated = service.localizeImportedExercises();
        return ResponseEntity.ok(Map.of(
            "updated", updated,
            "message", "Catálogo de exercícios normalizado para nomenclatura profissional pt-BR."
        ));
    }
}