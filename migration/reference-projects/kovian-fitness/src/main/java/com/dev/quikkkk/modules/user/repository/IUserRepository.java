package com.dev.quikkkk.modules.user.repository;

import com.dev.quikkkk.modules.user.entity.User;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface IUserRepository extends JpaRepository<User, String> {
    @Query("""
            SELECT u FROM User u
            LEFT JOIN FETCH u.roles
            WHERE LOWER(u.email) = LOWER(:email)
            """)
    Optional<User> findByEmailWithRoles(@Param("email") String email);

    Optional<User> findByEmailIgnoreCase(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") String id);

    @Query("SELECT u.enabled, u.credentialVersion FROM User u WHERE u.id = :id")
    Optional<Object[]> findSecurityStateById(@Param("id") String id);

    boolean existsByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = {
            "roles",
            "trainerProfile",
            "trainerProfile.specialization",
            "clientProfile"
    })
    @NullMarked
    Optional<User> findById(String id);

    @Query("SELECT u.id FROM User u")
    List<String> findAllUserIds();

    Optional<User> findByTelegramChatId(String telegramChatId);
}
