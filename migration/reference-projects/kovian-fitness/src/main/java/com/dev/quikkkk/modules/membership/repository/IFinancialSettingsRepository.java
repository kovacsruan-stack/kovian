package com.dev.quikkkk.modules.membership.repository;

import com.dev.quikkkk.modules.membership.entity.FinancialSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface IFinancialSettingsRepository extends JpaRepository<FinancialSettings, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM FinancialSettings s WHERE s.trainer.id = :trainerId")
    Optional<FinancialSettings> findByTrainerIdForUpdate(@Param("trainerId") String trainerId);

    Optional<FinancialSettings> findByTrainerId(String trainerId);
}
