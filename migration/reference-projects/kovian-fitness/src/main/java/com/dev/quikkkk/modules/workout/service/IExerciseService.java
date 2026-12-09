package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.modules.workout.dto.request.CreateExerciseRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdateExerciseRequest;
import com.dev.quikkkk.modules.workout.dto.response.ExerciseResponse;
import com.dev.quikkkk.core.dto.MessageResponse;
import com.dev.quikkkk.core.dto.PageResponse;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import com.dev.quikkkk.modules.workout.enums.ExerciseCategory;
import com.dev.quikkkk.modules.workout.enums.MuscleGroup;

public interface IExerciseService {
    ExerciseResponse createExercise(CreateExerciseRequest request);
    ExerciseResponse findExerciseById(String exerciseId);
    PageResponse<ExerciseResponse> findAllExercises(int page, int size, String search);
    PageResponse<ExerciseResponse> findAllExercisesWithFilters(int page, int size, String search, ExerciseCategory category, MuscleGroup muscle, String equipment, String difficulty, String source, Boolean hasVideo, Boolean hasImage);
    PageResponse<ExerciseResponse> findAllActiveExercises(int page, int size);
    PageResponse<ExerciseResponse> findAllExercisesByCategory(ExerciseCategory category, int page, int size);
    PageResponse<ExerciseResponse> findAllExercisesByMuscleGroup(MuscleGroup muscleGroup, int page, int size);
    PageResponse<ExerciseResponse> findMyExercises(int page, int size, String search);
    Exercise getActiveExerciseEntity(String exerciseId);
    ExerciseResponse updateExercise(String exerciseId, UpdateExerciseRequest request);
    MessageResponse activateExercise(String exerciseId);
    MessageResponse deactivateExercise(String exerciseId);
}
