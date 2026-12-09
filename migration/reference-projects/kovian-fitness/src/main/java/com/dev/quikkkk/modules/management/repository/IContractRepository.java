package com.dev.quikkkk.modules.management.repository;

import com.dev.quikkkk.modules.management.entity.Contract;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IContractRepository extends JpaRepository<Contract, String> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"membership"})
    List<Contract> findAllByClientIdOrderByCreatedDateDesc(String clientId);
    List<Contract> findAllByClientIdAndActiveTrueOrderByCreatedDateDesc(String clientId);
    boolean existsByMembershipIdAndAcceptedAtIsNotNull(String membershipId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Contract c WHERE c.id = :id")
    java.util.Optional<Contract> findByIdForUpdate(@Param("id") String id);
}
