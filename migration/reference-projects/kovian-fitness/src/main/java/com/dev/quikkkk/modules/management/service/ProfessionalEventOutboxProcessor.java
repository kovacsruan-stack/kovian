package com.dev.quikkkk.modules.management.service;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
@Service @RequiredArgsConstructor
public class ProfessionalEventOutboxProcessor {
 private final ProfessionalEventOutboxService outbox; private final ProfessionalAutomationService automation; private final MeterRegistry metrics;
 @Value("\u0024{app.professional-outbox.max-attempts:5}") private int configuredMaxAttempts;
 public int process(int limit,int maxAttempts){ maxAttempts=Math.max(1,configuredMaxAttempts);String worker=UUID.randomUUID().toString();int processed=0;for(int i=0;i<Math.max(1,Math.min(limit,100));i++){var claim=outbox.claim(worker);if(claim.isEmpty())break;var item=claim.get();long start=System.nanoTime();try{automation.publish(item.getEventType(),item.getReferenceId(),item.getClient()==null?null:item.getClient().getId(),item.getAssignee(),item.getActor());outbox.markProcessed(item.getId(),worker);metrics.timer("professional.outbox.processing.latency").record(java.time.Duration.ofNanos(System.nanoTime()-start));processed++;}catch(Exception ex){outbox.markFailure(item.getId(),worker,ex,maxAttempts);metrics.timer("professional.outbox.processing.latency").record(java.time.Duration.ofNanos(System.nanoTime()-start));}}return processed;}
}