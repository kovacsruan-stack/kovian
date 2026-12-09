package com.dev.quikkkk.modules.workout.dto.response;

import com.dev.quikkkk.modules.workout.enums.ExerciseCategory;
import com.dev.quikkkk.modules.workout.enums.MuscleGroup;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.Set;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExerciseResponse {
    private String id;
    private String name;
    private String originalName;
    private String description;
    private ExerciseCategory category;
    private MuscleGroup primaryMuscleGroup;
    private Set<MuscleGroup> secondaryMuscleGroups;
    private String videoUrl;
    private String imageUrl;
    private String instructions;
    private String externalSource;
    private String externalId;
    private String sourceLicense;
    private String mediaType;
    private String mediaAttribution;
    private String equipment;
    private String difficulty;
    private String movementPattern;
    private String exerciseType;
    private boolean unilateral;
    private String contraindications;
    private String coachingCues;
    private String aiMetadata;
    private boolean active;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
