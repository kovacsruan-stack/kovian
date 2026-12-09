package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.WorkoutFeedback;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface IWorkoutFeedbackRepository extends JpaRepository<WorkoutFeedback,String> {
 Page<WorkoutFeedback> findByClientIdOrderByCreatedDateDescIdDesc(String clientId,Pageable pageable);
 Optional<WorkoutFeedback> findFirstByExecutionSessionId(String executionSessionId);
}
