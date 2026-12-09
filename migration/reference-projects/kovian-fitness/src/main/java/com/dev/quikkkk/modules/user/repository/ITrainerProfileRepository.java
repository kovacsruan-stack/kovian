package com.dev.quikkkk.modules.user.repository;

import com.dev.quikkkk.modules.user.entity.TrainerProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ITrainerProfileRepository extends JpaRepository<TrainerProfile, String> {
    @Query("""
            SELECT t FROM TrainerProfile t
            LEFT JOIN FETCH t.specialization
            WHERE t.user.id = :userId
            """)
    Optional<TrainerProfile> findByUserIdWithSpecializations(@Param("userId") String id);

    Optional<TrainerProfile> findTrainerProfileByUserId(String userId);

    Optional<TrainerProfile> findTrainerProfileById(String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM TrainerProfile t WHERE t.id = :id")
    Optional<TrainerProfile> findByIdForUpdate(@Param("id") String id);

    @Query("""
            SELECT CASE WHEN COUNT(t) > 0 THEN true ELSE false END
            FROM TrainerProfile t
            WHERE LOWER(TRIM(t.cref)) = LOWER(TRIM(:cref))
              AND UPPER(TRIM(t.crefState)) = UPPER(TRIM(:crefState))
              AND t.id <> :id
            """)
    boolean existsByCrefAndStateAndIdNot(@Param("cref") String cref, @Param("crefState") String crefState, @Param("id") String id);

    @Query("""
            SELECT t FROM TrainerProfile t
            LEFT JOIN t.specialization s
            WHERE t.active = true
            AND (
                :search IS NULL
                OR :search = ''
                OR LOWER (t.firstname) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER (t.lastname) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%'))
            )
            """)
    Page<TrainerProfile> findActiveWithOptionalSearch(
            @Param("search") String search,
            Pageable pageable
    );
}