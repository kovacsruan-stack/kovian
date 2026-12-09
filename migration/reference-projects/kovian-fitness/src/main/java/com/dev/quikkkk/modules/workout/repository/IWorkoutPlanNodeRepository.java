package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.WorkoutPlanNode;
import com.dev.quikkkk.modules.workout.enums.WorkoutPlanNodeType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface IWorkoutPlanNodeRepository extends JpaRepository<WorkoutPlanNode, String> {
    List<WorkoutPlanNode> findByWorkoutPlanIdOrderByOrderIndexAsc(String workoutPlanId);
    List<WorkoutPlanNode> findByWorkoutPlanIdAndNodeTypeOrderByOrderIndexAsc(String workoutPlanId, WorkoutPlanNodeType nodeType);
    List<WorkoutPlanNode> findByParentIdOrderByOrderIndexAsc(String parentId);

    Optional<WorkoutPlanNode> findFirstByWorkoutPlanIdAndNodeTypeAndWeekNumberAndSessionNumber(
            String workoutPlanId,
            WorkoutPlanNodeType nodeType,
            Integer weekNumber,
            Integer sessionNumber
    );

    boolean existsByWorkoutPlanIdAndNodeTypeAndWeekNumber(
            String workoutPlanId,
            WorkoutPlanNodeType nodeType,
            Integer weekNumber
    );
    boolean existsByWorkoutPlanIdAndParentIdAndOrderIndex(String workoutPlanId, String parentId, Integer orderIndex);
    boolean existsByWorkoutPlanIdAndParentIdAndOrderIndexAndIdNot(String workoutPlanId, String parentId, Integer orderIndex, String id);
}
