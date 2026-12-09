package com.dev.quikkkk.core.idempotency;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ApiIdempotencyCleanupJob {
 private final ApiIdempotencyService service;
 public ApiIdempotencyCleanupJob(ApiIdempotencyService service){this.service=service;}
 @Scheduled(cron="${app.idempotency.cleanup-cron:0 40 3 * * *}")
 public void cleanup(){service.cleanupExpired();}
}