package com.dev.quikkkk.modules.management.repository;

import com.dev.quikkkk.modules.management.entity.CommercialPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

@Repository
public interface ICommercialPlanRepository extends JpaRepository<CommercialPlan, String> {
    List<CommercialPlan> findAllByActiveTrueOrderByCreatedDateDesc();
    List<CommercialPlan> findAllByTrainerIdOrderByCreatedDateDesc(String trainerId);
    List<CommercialPlan> findAllByTrainerIdAndActiveTrueOrderByCreatedDateDesc(String trainerId);

    @Modifying
    @Query("UPDATE CommercialPlan p SET p.active = false, p.salesStatus = 'CLOSED' WHERE p.trainer.id = :trainerId")
    int closePlansForTrainer(@Param("trainerId") String trainerId);
    List<CommercialPlan> findAllByOrderByCreatedDateDesc();
}
