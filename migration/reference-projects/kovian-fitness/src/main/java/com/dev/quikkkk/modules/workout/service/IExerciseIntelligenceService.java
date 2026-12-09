package com.dev.quikkkk.modules.workout.service;

import com.dev.quikkkk.modules.workout.dto.request.CreateExerciseRelationshipRequest;
import com.dev.quikkkk.modules.workout.dto.response.ExerciseRelationshipResponse;
import java.util.List;

public interface IExerciseIntelligenceService {
    List<ExerciseRelationshipResponse> listRelationships(String exerciseId);
    List<ExerciseRelationshipResponse> listSubstitutions(String exerciseId);
    ExerciseRelationshipResponse createRelationship(String exerciseId, CreateExerciseRelationshipRequest request);
    void deleteRelationship(String exerciseId, String relationshipId);
}
