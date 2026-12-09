package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.management.repository.IProfessionalFollowUpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service @RequiredArgsConstructor
public class ProfessionalFollowUpNotificationProcessor {
 private final IProfessionalFollowUpRepository repository;
 private final ProfessionalNotificationService notificationService;
 private final MeterRegistry metrics;

 @Transactional
 public int processDue(int limit){ long started=System.nanoTime(); metrics.counter("professional.followup.scheduler.runs").increment();
  var due=repository.findDueForNotification(LocalDateTime.now(),LocalDate.now(),PageRequest.of(0,Math.max(1,Math.min(limit,200))));
  int processed=0;
  for(var f:due){
   if(f.getAssignedTo()==null||f.getAssignedTo().isBlank()) continue;
   f.setLastDueNotificationDate(LocalDate.now());
   notificationService.create(f.getAssignedTo(),f.getClient().getId(),"FOLLOW_UP_DUE","Follow-up pendente",f.getTitle(),f.getId(),"follow-up-due:"+f.getId()+":"+LocalDate.now());
   processed++; metrics.counter("professional.followup.notifications.processed").increment();
  }
  metrics.timer("professional.followup.scheduler.duration").record(java.time.Duration.ofNanos(System.nanoTime()-started)); return processed;
 }
}
