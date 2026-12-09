package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.ExerciseRelationship;
import com.dev.quikkkk.modules.workout.enums.ExerciseRelationshipType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface IExerciseRelationshipRepository extends JpaRepository<ExerciseRelationship,String> {
    List<ExerciseRelationship> findBySourceExerciseIdAndRelationshipTypeAndTargetExerciseActiveTrueOrderByCompatibilityScoreDesc(String exerciseId, ExerciseRelationshipType type);
    List<ExerciseRelationship> findBySourceExerciseIdOrderByRelationshipTypeAscCompatibilityScoreDesc(String exerciseId);
    Optional<ExerciseRelationship> findBySourceExerciseIdAndTargetExerciseIdAndRelationshipType(String sourceId,String targetId,ExerciseRelationshipType type);
}
