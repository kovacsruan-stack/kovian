package com.dev.quikkkk.modules.workout.dto.request;

import com.dev.quikkkk.modules.workout.enums.ExerciseRelationshipType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Getter @Setter
public class CreateExerciseRelationshipRequest {
    @NotBlank private String targetExerciseId;
    @NotNull private ExerciseRelationshipType relationshipType;
    @DecimalMin("0.0") @DecimalMax("100.0") private BigDecimal compatibilityScore;
    private String reason;
}
