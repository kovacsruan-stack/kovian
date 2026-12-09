package com.dev.quikkkk.modules.management.repository;

import com.dev.quikkkk.modules.management.entity.TrainerTask;
import com.dev.quikkkk.modules.management.enums.TrainerTaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ITrainerTaskRepository extends JpaRepository<TrainerTask,String> {
 List<TrainerTask> findByAssignedToUserIdOrderByStatusAscPriorityAscDueAtAscCreatedDateDesc(String userId);
 List<TrainerTask> findByAssignedToUserIdAndStatusOrderByPriorityAscDueAtAscCreatedDateDesc(String userId, TrainerTaskStatus status);
 Optional<TrainerTask> findByAssignedToUserIdAndSourceKey(String userId,String sourceKey);
}