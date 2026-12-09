package com.dev.quikkkk.modules.workout.service.impl;

import com.dev.quikkkk.modules.workout.repository.IExerciseRepository;
import com.dev.quikkkk.modules.workout.service.ExercisePtBrCatalogMigrationService;
import com.dev.quikkkk.modules.workout.service.ExercisePtBrLocalizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ExercisePtBrCatalogMigrationServiceImpl implements ExercisePtBrCatalogMigrationService {
    private static final String PUBLIC_SOURCE = "yuhonas/free-exercise-db";
    private final IExerciseRepository repository;
    private final ExercisePtBrLocalizationService localizationService;

    @Override
    @Transactional
    @CacheEvict(value = {"lists", "exercises"}, allEntries = true)
    public int localizeImportedExercises() {
        var exercises = repository.findAllByExternalSource(PUBLIC_SOURCE);
        int updated = 0;
        for (var exercise : exercises) {
            if (exercise.getOriginalName() == null || exercise.getOriginalName().isBlank()) {
                exercise.setOriginalName(exercise.getName());
            }
            localizationService.localize(exercise);
            repository.save(exercise);
            updated++;
        }
        return updated;
    }
}