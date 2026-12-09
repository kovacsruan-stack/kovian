package com.dev.quikkkk.modules.workout.dto.response;

import com.dev.quikkkk.modules.workout.enums.ExerciseRelationshipType;
import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;

@Getter @Builder
public class ExerciseRelationshipResponse {
    private String id;
    private String targetExerciseId;
    private String targetExerciseName;
    private ExerciseRelationshipType relationshipType;
    private BigDecimal compatibilityScore;
    private String reason;
}
