package com.dev.quikkkk.modules.management.repository;

import com.dev.quikkkk.modules.management.entity.TrainingClass;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ITrainingClassRepository extends JpaRepository<TrainingClass, String> {
    List<TrainingClass> findAllByActiveTrueOrderByDayOfWeekAscStartTimeAsc();
    List<TrainingClass> findAllByOrderByDayOfWeekAscStartTimeAsc();
    List<TrainingClass> findAllByTrainerIdOrderByDayOfWeekAscStartTimeAsc(String trainerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from TrainingClass c where c.id = :id")
    Optional<TrainingClass> findByIdForUpdate(@Param("id") String id);
}
