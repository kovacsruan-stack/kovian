package com.dev.quikkkk.modules.management.service;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Component @RequiredArgsConstructor
public class ProfessionalEventOutboxScheduler {
 private final ProfessionalEventOutboxProcessor processor; private final ProfessionalEventOutboxService outbox;
 @Scheduled(fixedDelayString="\u0024{app.professional-outbox.poll-ms:5000}")
 public void process(){processor.process(50,5);}
 @Scheduled(fixedDelayString="\u0024{app.professional-outbox.recovery-ms:60000}")
 public void recover(){outbox.recoverStale(java.time.Duration.ofMinutes(10));}
 @Scheduled(fixedDelayString="\u0024{app.professional-outbox.retention-ms:86400000}")
 public void purge(){outbox.purgeProcessed(java.time.Duration.ofDays(30));}
}