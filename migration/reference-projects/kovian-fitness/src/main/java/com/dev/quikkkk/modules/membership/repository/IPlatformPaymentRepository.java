package com.dev.quikkkk.modules.membership.repository;

import com.dev.quikkkk.modules.membership.entity.PlatformPayment;
import com.dev.quikkkk.modules.membership.enums.PlatformPaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface IPlatformPaymentRepository extends JpaRepository<PlatformPayment, String> {
    Page<PlatformPayment> findAllByUserIdOrderByCreatedDateDesc(String userId, Pageable pageable);
    Page<PlatformPayment> findAllByOrderByCreatedDateDesc(Pageable pageable);
    boolean existsBySubscriptionIdAndStatus(String subscriptionId, PlatformPaymentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PlatformPayment p WHERE p.id = :id")
    Optional<PlatformPayment> findByIdForUpdate(@Param("id") String id);
}
