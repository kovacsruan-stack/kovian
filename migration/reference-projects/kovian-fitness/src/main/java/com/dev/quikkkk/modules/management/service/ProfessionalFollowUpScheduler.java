package com.dev.quikkkk.modules.management.service;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
@Component @RequiredArgsConstructor
public class ProfessionalFollowUpScheduler {
 private final ProfessionalFollowUpNotificationProcessor processor;
 @Scheduled(fixedDelayString="${app.professional.follow-up-notification-delay-ms:300000}")
 public void notifyDueFollowUps(){
  processor.processDue(200);
 }
}
