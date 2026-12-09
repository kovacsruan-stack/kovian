package com.dev.quikkkk.modules.workout.mapper;

import com.dev.quikkkk.modules.workout.dto.request.CreateExerciseRequest;
import com.dev.quikkkk.modules.workout.dto.request.UpdateExerciseRequest;
import com.dev.quikkkk.modules.workout.dto.response.ExerciseResponse;
import com.dev.quikkkk.modules.workout.entity.Exercise;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

@Service
public class ExerciseMapper {
    public Exercise toEntity(CreateExerciseRequest request, String userId) {
        return Exercise.builder()
                .name(request.getName())
                .description(request.getDescription())
                .category(request.getCategory())
                .primaryMuscleGroup(request.getPrimaryMuscleGroup())
                .secondaryMuscleGroups(request.getSecondaryMuscleGroups() == null
                        ? new HashSet<>()
                        : new HashSet<>(request.getSecondaryMuscleGroups())
                )
                .videoUrl(request.getVideoUrl())
                .imageUrl(request.getImageUrl())
                .instructions(request.getInstructions())
                .movementPattern(request.getMovementPattern())
                .exerciseType(request.getExerciseType())
                .unilateral(Boolean.TRUE.equals(request.getUnilateral()))
                .contraindications(request.getContraindications())
                .coachingCues(request.getCoachingCues())
                .aiMetadata(request.getAiMetadata())
                .createdBy(userId)
                .active(true)
                .build();
    }

    public ExerciseResponse toResponse(Exercise exercise) {
        return ExerciseResponse.builder()
                .id(exercise.getId())
                .name(exercise.getName())
                .originalName(exercise.getOriginalName())
                .description(exercise.getDescription())
                .category(exercise.getCategory())
                .primaryMuscleGroup(exercise.getPrimaryMuscleGroup())
                .secondaryMuscleGroups(exercise.getSecondaryMuscleGroups() == null
                        ? Set.of()
                        : new HashSet<>(exercise.getSecondaryMuscleGroups())
                )
                .videoUrl(exercise.getVideoUrl())
                .imageUrl(exercise.getImageUrl())
                .instructions(exercise.getInstructions())
                .externalSource(exercise.getExternalSource())
                .externalId(exercise.getExternalId())
                .sourceLicense(exercise.getSourceLicense())
                .mediaType(exercise.getMediaType())
                .mediaAttribution(exercise.getMediaAttribution())
                .equipment(exercise.getEquipment())
                .difficulty(exercise.getDifficulty())
                .movementPattern(exercise.getMovementPattern())
                .exerciseType(exercise.getExerciseType())
                .unilateral(exercise.isUnilateral())
                .contraindications(exercise.getContraindications())
                .coachingCues(exercise.getCoachingCues())
                .aiMetadata(exercise.getAiMetadata())
                .active(exercise.isActive())
                .createdAt(exercise.getCreatedDate())
                .build();
    }

    public void update(Exercise exercise, UpdateExerciseRequest request, String userId) {
        if (request.getName() != null) exercise.setName(request.getName());
        if (request.getDescription() != null) exercise.setDescription(request.getDescription());
        if (request.getCategory() != null) exercise.setCategory(request.getCategory());
        if (request.getPrimaryMuscleGroup() != null) exercise.setPrimaryMuscleGroup(request.getPrimaryMuscleGroup());
        if (request.getSecondaryMuscleGroups() != null)
            exercise.setSecondaryMuscleGroups(new HashSet<>(request.getSecondaryMuscleGroups()));
        if (request.getVideoUrl() != null) exercise.setVideoUrl(request.getVideoUrl());
        if (request.getImageUrl() != null) exercise.setImageUrl(request.getImageUrl());
        if (request.getInstructions() != null) exercise.setInstructions(request.getInstructions());
        if (request.getMovementPattern() != null) exercise.setMovementPattern(request.getMovementPattern());
        if (request.getExerciseType() != null) exercise.setExerciseType(request.getExerciseType());
        if (request.getUnilateral() != null) exercise.setUnilateral(request.getUnilateral());
        if (request.getContraindications() != null) exercise.setContraindications(request.getContraindications());
        if (request.getCoachingCues() != null) exercise.setCoachingCues(request.getCoachingCues());
        if (request.getAiMetadata() != null) exercise.setAiMetadata(request.getAiMetadata());
        exercise.setLastModifiedBy(userId);
    }
}
