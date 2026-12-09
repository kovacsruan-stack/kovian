package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.MovementEvidence;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IMovementEvidenceRepository extends JpaRepository<MovementEvidence, String> {
    Page<MovementEvidence> findByExerciseIdOrderByCapturedAtDesc(String exerciseId, Pageable pageable);
}
