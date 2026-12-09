package com.dev.quikkkk.modules.workout.repository;

import com.dev.quikkkk.modules.workout.entity.ReplacementCredit;
import com.dev.quikkkk.modules.workout.enums.ReplacementCreditStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface IReplacementCreditRepository extends JpaRepository<ReplacementCredit, String> {
    List<ReplacementCredit> findAllByClientIdOrderByCreatedDateDesc(String clientId);

    List<ReplacementCredit> findAllByClientIdAndStatusOrderByValidUntilAsc(String clientId, ReplacementCreditStatus status);

    boolean existsByClientIdAndSourceSessionId(String clientId, String sourceSessionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReplacementCredit r where r.id = :id")
    Optional<ReplacementCredit> findByIdForUpdate(@Param("id") String id);

    @Query("select r from ReplacementCredit r where r.status = :status and r.validUntil < :now")
    List<ReplacementCredit> findExpired(@Param("status") ReplacementCreditStatus status, @Param("now") LocalDateTime now);
}
