package com.dev.quikkkk.modules.assessment.repository;

import com.dev.quikkkk.modules.assessment.entity.FitnessAssessment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface FitnessAssessmentRepository extends JpaRepository<FitnessAssessment,String> {
    Page<FitnessAssessment> findByClientIdOrderByAssessmentDateDescIdDesc(String clientId, Pageable pageable);
    Optional<FitnessAssessment> findFirstByClientIdOrderByAssessmentDateDescIdDesc(String clientId);
    List<FitnessAssessment> findTop2ByClientIdOrderByAssessmentDateDescIdDesc(String clientId);
}
