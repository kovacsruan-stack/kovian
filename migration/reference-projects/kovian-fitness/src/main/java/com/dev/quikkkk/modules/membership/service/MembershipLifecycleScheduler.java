package com.dev.quikkkk.modules.membership.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class MembershipLifecycleScheduler {

    private final IMembershipService membershipService;

    @Scheduled(fixedDelayString = "${fithub.membership.expiry-check-ms:300000}")
    public void expireOverdueMemberships() {
        int expired = membershipService.expireOverdueMemberships();
        if (expired > 0) {
            log.info("Membership lifecycle: {} active membership(s) expired.", expired);
        }
    }
}