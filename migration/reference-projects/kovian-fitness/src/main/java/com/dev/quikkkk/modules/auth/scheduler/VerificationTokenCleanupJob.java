package com.dev.quikkkk.modules.auth.scheduler;

import com.dev.quikkkk.modules.auth.repository.IVerificationTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
public class VerificationTokenCleanupJob {
    private static final Logger log = LoggerFactory.getLogger(VerificationTokenCleanupJob.class);
    private final IVerificationTokenRepository tokenRepository;

    public VerificationTokenCleanupJob(IVerificationTokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void cleanupExpiredTokens() {
        int deleted = tokenRepository.deleteExpiredOrUsed(LocalDateTime.now());
        log.info("VerificationToken cleanup: {} tokens deleted", deleted);
    }
}
