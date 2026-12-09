package com.dev.quikkkk.modules.notification.repository;

import com.dev.quikkkk.modules.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface INotificationRepository extends JpaRepository<Notification, String> {
    Page<Notification> findAllByRecipientId(String userId, Pageable pageable);

    void deleteByReadTrueAndCreatedDateBefore(LocalDateTime thirtyDaysAgo);

    Optional<Notification> findByIdAndRecipientId(String notificationId, String userId);

    @Modifying
    @Query("""
            UPDATE Notification n
            SET n.read = true,
                    n.readAt = :now
            WHERE n.recipient.id = :recipientId
            AND n.read = false
            """)
    int markAllAsReadByRecipientId(String recipientId, LocalDateTime now);

    /**
     * Atomically claims a scheduled notification for delivery.
     * Only one application instance can transition the record from unsent to sent.
     */
    @Modifying
    @Query("""
            UPDATE Notification n
            SET n.sent = true,
                n.sentAt = :sentAt
            WHERE n.id = :notificationId
              AND n.sent = false
            """)
    int markAsSentIfUnsent(@Param("notificationId") String notificationId,
                           @Param("sentAt") LocalDateTime sentAt);

    long countAllByRecipientIdAndReadIsFalse(String recipientId);

    List<Notification> findTop5ByRecipientIdOrderByCreatedDateDesc(String userId);

    @Query("""
            SELECT n FROM Notification n
            WHERE n.sent = false
            AND n.scheduledFor IS NOT NULL
            AND n.scheduledFor > :now
            ORDER BY n.scheduledFor ASC
            """)
    Page<Notification> findScheduledNotifications(LocalDateTime now, Pageable pageable);

    @Query("""
            SELECT n FROM Notification n
            WHERE n.sent = false
            AND n.scheduledFor IS NOT NULL
            AND n.scheduledFor <= :now
            ORDER BY n.scheduledFor ASC
            """)
    Page<Notification> findDueScheduledNotifications(LocalDateTime now, Pageable pageable);
}
