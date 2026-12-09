package com.dev.quikkkk.modules.assessment.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public record FitnessAssessmentDto(String id,String clientId,LocalDateTime assessmentDate,String assessmentType,String protocolName,Double heightCm,Double weightKg,Double bodyFatPercentage,Double muscleMassKg,Double flexibilityScore,Double resistanceScore,Double strengthScore,String postureNotes,String postureFrontNotes,String postureSideNotes,String postureBackNotes,String neuromotorTestName,Double neuromotorResult,String neuromotorNotes,String anamnesisNotes,boolean parqCleared,String notes){
 public record Request(@NotBlank String clientId,@NotNull @PastOrPresent LocalDateTime assessmentDate,@NotBlank @Size(max=40) String assessmentType,@Size(max=120) String protocolName,@Positive Double heightCm,@Positive Double weightKg,@PositiveOrZero @Max(100) Double bodyFatPercentage,@PositiveOrZero Double muscleMassKg,@PositiveOrZero Double flexibilityScore,@PositiveOrZero Double resistanceScore,@PositiveOrZero Double strengthScore,@Size(max=10000) String postureNotes,@Size(max=10000) String postureFrontNotes,@Size(max=10000) String postureSideNotes,@Size(max=10000) String postureBackNotes,@Size(max=120) String neuromotorTestName,@PositiveOrZero Double neuromotorResult,@Size(max=10000) String neuromotorNotes,@Size(max=10000) String anamnesisNotes,boolean parqCleared,@Size(max=10000) String notes){}
}
