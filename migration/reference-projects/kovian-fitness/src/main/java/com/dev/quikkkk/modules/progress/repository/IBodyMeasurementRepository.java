package com.dev.quikkkk.modules.progress.repository;

import com.dev.quikkkk.modules.progress.entity.BodyMeasurement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface IBodyMeasurementRepository extends JpaRepository<BodyMeasurement, String> {
    Optional<BodyMeasurement> findFirstByClientIdAndMeasurementDateBeforeOrderByMeasurementDateDesc(
            String clientId,
            LocalDateTime date
    );

    default Optional<BodyMeasurement> findPreviousMeasurement(String clientId, LocalDateTime date) {
        return findFirstByClientIdAndMeasurementDateBeforeOrderByMeasurementDateDesc(clientId, date);
    }

    Page<BodyMeasurement> findBodyMeasurementsByClientId(String clientId, Pageable pageable);

    Optional<BodyMeasurement> findFirstByClientIdOrderByMeasurementDateDesc(String clientId);

    List<BodyMeasurement> findAllBodyMeasurementsByClientId(String clientId);
}
