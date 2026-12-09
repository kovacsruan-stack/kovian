package com.dev.quikkkk.modules.user.repository;

import com.dev.quikkkk.modules.membership.enums.MembershipStatus;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IClientProfileRepository extends JpaRepository<ClientProfile, String> {
    @Query("SELECT c FROM ClientProfile c WHERE c.user.id = :userId")
    Optional<ClientProfile> findByUserId(@Param("userId") String userId);

    @EntityGraph(attributePaths = {"user"})
    @Query("SELECT c FROM ClientProfile c WHERE c.id = :id")
    Optional<ClientProfile> findWithUserById(@Param("id") String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM ClientProfile c WHERE c.id = :id")
    Optional<ClientProfile> findByIdForUpdate(@Param("id") String id);

    boolean existsByPhone(String phone);

    @Query("SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END FROM ClientProfile c WHERE c.phone = :phone AND c.id <> :id")
    boolean existsByPhoneAndIdNot(@Param("phone") String phone, @Param("id") String id);

    @EntityGraph(attributePaths = {"user", "memberships"})
    @Query("""
            SELECT DISTINCT c FROM ClientProfile c
            LEFT JOIN FETCH c.user
            WHERE c.active = true
            AND (:search IS NULL OR :search = ''
                    OR LOWER(c.lastname) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(c.firstname) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(c.phone) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(c.user.email) LIKE LOWER(CONCAT('%', :search, '%'))
                ) ORDER BY c.createdDate DESC
            """)
    Page<ClientProfile> findActiveWithOptionalSearch(@Param("search") String search, Pageable pageable);

    @Query("""
            SELECT DISTINCT c FROM ClientProfile c
            LEFT JOIN FETCH c.user
            JOIN c.trainingSessions s
            WHERE c.active = true
              AND s.trainer.user.id = :trainerUserId
            AND (:search IS NULL OR :search = ''
                    OR LOWER(c.lastname) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(c.firstname) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(c.phone) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(c.user.email) LIKE LOWER(CONCAT('%', :search, '%'))
                ) ORDER BY c.createdDate DESC
            """)
    Page<ClientProfile> findActiveWithOptionalSearchByTrainerUserId(
            @Param("search") String search,
            @Param("trainerUserId") String trainerUserId,
            Pageable pageable);

    @Query("""
            SELECT c FROM ClientProfile c
            JOIN c.memberships m
            WHERE m.status = :status
            AND c.user.id = :userId
            """)
    Optional<ClientProfile> findByUserIdAndActiveMembership(
            @Param("userId") String userId,
            @Param("status") MembershipStatus status
    );

    List<ClientProfile> findAllByActiveTrue();

    @Query("SELECT COUNT(c) FROM ClientProfile c WHERE c.active = true")
    Integer findAllActiveClients();

    @Query("""
            SELECT DISTINCT c.id
            FROM TrainingSession s JOIN s.clients c
            WHERE c.active = true AND s.trainer.user.id = :trainerUserId
            """)
    List<String> findActiveIdsByTrainerUserId(@Param("trainerUserId") String trainerUserId);

    @Query("SELECT c.id FROM ClientProfile c WHERE c.active = true")
    List<String> findAllActiveIds();
}