package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.modules.workout.entity.Exercise;

public interface ExercisePtBrLocalizationService {
    LocalizedExercise localize(String originalName, String originalDescription, String originalInstructions, String equipment, String difficulty);

    void localize(Exercise exercise);
    
    record LocalizedExercise(String name, String description, String instructions, String equipment, String difficulty) {}
}