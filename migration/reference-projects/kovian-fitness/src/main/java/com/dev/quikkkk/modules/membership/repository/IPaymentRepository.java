package com.dev.quikkkk.modules.membership.repository;

import com.dev.quikkkk.modules.membership.dto.response.RevenueStatsResponse;
import com.dev.quikkkk.modules.membership.entity.Payment;
import com.dev.quikkkk.modules.membership.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface IPaymentRepository extends JpaRepository<Payment, String> {
    @Query("FROM Payment p WHERE p.client.id = :clientId")
    Page<Payment> findPaymentsByClientId(@Param("clientId") String clientId, Pageable pageable);

    @Query("""
            FROM Payment p
            WHERE (:status IS NULL OR p.status = :status)
              AND (:clientId IS NULL OR p.client.id = :clientId)
              AND EXISTS (
                    SELECT 1
                    FROM TrainingSession s
                    JOIN s.clients c
                    WHERE c.id = p.client.id
                      AND s.trainer.id = :trainerId
              )
            ORDER BY p.dueDate ASC, p.paymentDate DESC
            """)
    Page<Payment> findFinancialPaymentsForTrainer(
            @Param("status") PaymentStatus status,
            @Param("clientId") String clientId,
            @Param("trainerId") String trainerId,
            Pageable pageable);

    @Query("FROM Payment p WHERE (:status IS NULL OR p.status = :status) AND (:clientId IS NULL OR p.client.id = :clientId) ORDER BY p.dueDate ASC, p.paymentDate DESC")
    Page<Payment> findFinancialPayments(@Param("status") PaymentStatus status, @Param("clientId") String clientId, Pageable pageable);

    @Query("SELECT SUM(p.amount) FROM Payment p WHERE p.status = 'PAID'")
    BigDecimal findPaymentsWhereStatusPaid();

    @Query("""
            SELECT new com.dev.quikkkk.modules.membership.dto.response.RevenueStatsResponse(
                        CAST(p.createdDate AS DATE) AS date,
                        COALESCE(SUM(p.amount), 0) AS revenue
            )
            FROM Payment p
            WHERE p.status = 'PAID'
            AND p.createdDate >= :from
            AND p.createdDate < :to
            GROUP BY CAST(p.createdDate AS DATE)
            ORDER BY CAST(p.createdDate AS DATE)
            """)
    List<RevenueStatsResponse> findRevenueStatsByDateRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    boolean existsByTransactionHash(String transactionHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.id = :id")
    java.util.Optional<Payment> findByIdForUpdate(@Param("id") String id);
}
