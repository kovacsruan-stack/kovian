package com.dev.quikkkk.modules.notification.scheduler;

import com.dev.quikkkk.modules.notification.dto.response.NotificationResponse;
import com.dev.quikkkk.modules.notification.entity.Notification;
import com.dev.quikkkk.modules.notification.mapper.NotificationMapper;
import com.dev.quikkkk.modules.notification.realtime.INotificationRealtimeService;
import com.dev.quikkkk.modules.notification.repository.INotificationRepository;
import com.dev.quikkkk.modules.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationScheduler {
    private static final String UNREAD_COUNT_KEY = "notification:unread:user:";

    private final INotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final INotificationRealtimeService notificationRealtimeService;
    private final StringRedisTemplate redisTemplate;

    @Scheduled(fixedDelayString = "${fithub.notifications.scheduler-delay-ms:60000}")
    @Transactional
    public void deliverScheduledNotifications() {
        LocalDateTime now = LocalDateTime.now();
        List<Notification> due = notificationRepository.findDueScheduledNotifications(
                now,
                PageRequest.of(0, 100, Sort.by(Sort.Direction.ASC, "scheduledFor"))
        ).getContent();

        for (Notification notification : due) {
            if (notificationRepository.markAsSentIfUnsent(notification.getId(), now) != 1) continue;

            User recipient = notification.getRecipient();
            if (recipient == null) continue;
            String userId = recipient.getId();
            incrementUnreadCount(userId);
            NotificationResponse response = notificationMapper.toResponse(notification);
            long unread = getUnreadCount(userId);
            notificationRealtimeService.publishToUser(userId,
                    com.dev.quikkkk.modules.notification.dto.response.NotificationRealtimeEventResponse.builder()
                            .eventType("notification.created")
                            .notification(response)
                            .unreadCount(unread)
                            .timestamp(now)
                            .build());
        }
    }

    @Scheduled(cron = "0 20 3 * * *")
    @Transactional
    public void cleanupReadNotifications() {
        notificationRepository.deleteByReadTrueAndCreatedDateBefore(LocalDateTime.now().minusDays(30));
    }

    private void incrementUnreadCount(String userId) {
        String key = UNREAD_COUNT_KEY + userId;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
            redisTemplate.opsForValue().increment(key);
        } else {
            long count = notificationRepository.countAllByRecipientIdAndReadIsFalse(userId);
            redisTemplate.opsForValue().set(key, String.valueOf(count), 7, TimeUnit.DAYS);
        }
    }

    private long getUnreadCount(String userId) {
        String key = UNREAD_COUNT_KEY + userId;
        String cached = redisTemplate.opsForValue().get(key);
        if (cached != null) return Long.parseLong(cached);
        long count = notificationRepository.countAllByRecipientIdAndReadIsFalse(userId);
        redisTemplate.opsForValue().set(key, String.valueOf(count), 7, TimeUnit.DAYS);
        return count;
    }
}
