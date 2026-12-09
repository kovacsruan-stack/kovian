package com.dev.quikkkk.modules.management.repository;

import com.dev.quikkkk.modules.management.entity.ClassEnrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IClassEnrollmentRepository extends JpaRepository<ClassEnrollment, String> {
    boolean existsByTrainingClassIdAndClientIdAndStatus(String classId, String clientId, String status);

    List<ClassEnrollment> findAllByTrainingClassIdAndStatusOrderByCreatedDateAsc(String classId, String status);

    Optional<ClassEnrollment> findFirstByTrainingClassIdAndClientIdAndStatusOrderByCreatedDateAsc(
            String classId, String clientId, String status);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"trainingClass"})
    List<ClassEnrollment> findAllByClientIdAndStatusOrderByCreatedDateDesc(String clientId, String status);

    @Query("select count(e) from ClassEnrollment e where e.trainingClass.id = :classId and e.status = :status")
    long countByTrainingClassIdAndStatus(@Param("classId") String classId, @Param("status") String status);
}
