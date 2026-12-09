package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.ExtraWorkout;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IExtraWorkoutRepository extends JpaRepository<ExtraWorkout,String> {
    Page<ExtraWorkout> findByClientIdOrderByCreatedDateDesc(String clientId, Pageable pageable);
    Page<ExtraWorkout> findByTrainerIdOrderByCreatedDateDesc(String trainerId, Pageable pageable);
}
