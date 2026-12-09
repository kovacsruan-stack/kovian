package com.dev.quikkkk.modules.membership.repository;
import jakarta.persistence.LockModeType;

import com.dev.quikkkk.modules.membership.entity.PlatformSubscription;
import com.dev.quikkkk.modules.membership.enums.PlatformSubscriptionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface IPlatformSubscriptionRepository extends JpaRepository<PlatformSubscription, String> {
    Optional<PlatformSubscription> findTopByUserIdOrderByCreatedDateDesc(String userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM PlatformSubscription s WHERE s.id = :id")
    Optional<PlatformSubscription> findByIdForUpdate(@Param("id") String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM PlatformSubscription s WHERE s.user.id = :userId AND s.status = :status")
    Optional<PlatformSubscription> findByUserIdAndStatusForUpdate(@Param("userId") String userId, @Param("status") PlatformSubscriptionStatus status);

    Optional<PlatformSubscription> findByUserIdAndStatus(String userId, PlatformSubscriptionStatus status);

    boolean existsByUserIdAndStatus(String userId, PlatformSubscriptionStatus status);

    Page<PlatformSubscription> findAllByOrderByCreatedDateDesc(Pageable pageable);

    @Modifying
    @Query("""
            UPDATE PlatformSubscription s
            SET s.status = :expired
            WHERE s.status = :active
              AND s.currentPeriodEnd IS NOT NULL
              AND s.currentPeriodEnd < :now
            """)
    int expireActiveSubscriptions(@Param("active") PlatformSubscriptionStatus active,
                                  @Param("expired") PlatformSubscriptionStatus expired,
                                  @Param("now") LocalDateTime now);
}
