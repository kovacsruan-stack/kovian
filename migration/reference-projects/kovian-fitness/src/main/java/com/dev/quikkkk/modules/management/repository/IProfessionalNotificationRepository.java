package com.dev.quikkkk.modules.management.repository;
import jakarta.persistence.LockModeType;
import com.dev.quikkkk.modules.management.entity.ProfessionalNotification;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.*;
public interface IProfessionalNotificationRepository extends JpaRepository<ProfessionalNotification,String>{
 Optional<ProfessionalNotification> findByIdempotencyKey(String key);
 Page<ProfessionalNotification> findByRecipientUserIdOrderByCreatedDateDesc(String recipientUserId,Pageable pageable);
 long countByRecipientUserIdAndReadAtIsNull(String recipientUserId);
 @Query("select n.type, count(n) from ProfessionalNotification n where n.recipientUserId=:userId and n.createdDate>=:since group by n.type order by count(n) desc")
 List<Object[]> countByTypeSince(@Param("userId") String userId,@Param("since") LocalDateTime since);
 @Query("select n from ProfessionalNotification n where n.recipientUserId=:userId and n.createdDate>:since order by n.createdDate asc")
 List<ProfessionalNotification> findSince(@Param("userId") String userId,@Param("since") LocalDateTime since,Pageable pageable);
 @Query("select n from ProfessionalNotification n where n.recipientUserId=:userId and n.readAt is null order by n.createdDate desc")
 List<ProfessionalNotification> findUnreadByRecipient(@Param("userId") String userId,Pageable pageable);
 @Modifying
 @Query("update ProfessionalNotification n set n.readAt=:now where n.recipientUserId=:userId and n.readAt is null")
 int markAllRead(@Param("userId") String userId,@Param("now") LocalDateTime now);
 @Query("select n from ProfessionalNotification n where n.readAt is null and n.recipientUserId=:userId and n.createdDate<=:now order by n.createdDate desc")
 List<ProfessionalNotification> findUnread(@Param("userId") String userId,@Param("now") LocalDateTime now,Pageable pageable);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select n from ProfessionalNotification n where n.id=:id")
 Optional<ProfessionalNotification> findByIdForUpdate(@Param("id") String id);
}
