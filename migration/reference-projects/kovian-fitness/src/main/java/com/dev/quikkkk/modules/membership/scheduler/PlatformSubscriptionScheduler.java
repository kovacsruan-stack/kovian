package com.dev.quikkkk.modules.membership.scheduler;

import com.dev.quikkkk.modules.membership.service.IPlatformSubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PlatformSubscriptionScheduler {
    private final IPlatformSubscriptionService service;

    @Scheduled(cron = "0 0 * * * *")
    public void expireSubscriptions() {
        int expired = service.expireSubscriptions();
        if (expired > 0) {
            log.info("Platform subscriptions expired: {}", expired);
        }
    }
}
