package com.dev.quikkkk.modules.membership.repository;

import com.dev.quikkkk.modules.membership.entity.Membership;
import com.dev.quikkkk.modules.membership.enums.MembershipStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface IMembershipRepository extends JpaRepository<Membership, String> {
    boolean existsByClientIdAndStatus(String clientId, MembershipStatus status);

    boolean existsByPlanId(String planId);

    boolean existsByClientIdAndStatusAndEndDateAfterAndEndDateBefore(
            String clientId, MembershipStatus status, LocalDateTime after, LocalDateTime before);

    Page<Membership> findMembershipsByClientId(String clientId, Pageable pageable);

    Optional<Membership> findMembershipByClientIdAndStatus(String clientId, MembershipStatus status);

    List<Membership> findAllByClientIdOrderByCreatedDateDesc(String clientId);

    List<Membership> findByStatusAndEndDateBefore(MembershipStatus status, LocalDateTime endDate);

    @Modifying
    @Query("""
            UPDATE Membership m
            SET m.status = 'EXPIRED',
                m.lastModifiedDate = :now
            WHERE m.status = 'ACTIVE'
              AND m.endDate IS NOT NULL
              AND m.endDate <= :now
            """)
    int expireActiveMemberships(@Param("now") LocalDateTime now);

    @Query("SELECT COUNT(m) FROM Membership m WHERE m.status = 'ACTIVE'")
    Integer findAllActiveMemberships();

    @Modifying
    @Query("UPDATE Membership m SET m.visitsLeft = m.visitsLeft - 1 WHERE m.id = :id AND m.visitsLeft > 0")
    int decrementVisits(@Param("id") String id);

    @Query("SELECT m.visitsLeft FROM Membership m WHERE m.id = :id")
    Optional<Integer> findVisitsLeftById(@Param("id") String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT m FROM Membership m WHERE m.id = :id")
    Optional<Membership> findByIdForUpdate(@Param("id") String id);
}
