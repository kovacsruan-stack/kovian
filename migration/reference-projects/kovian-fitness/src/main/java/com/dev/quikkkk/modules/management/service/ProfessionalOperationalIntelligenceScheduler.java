package com.dev.quikkkk.modules.management.service;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.concurrent.atomic.AtomicBoolean;

@Component @RequiredArgsConstructor
public class ProfessionalOperationalIntelligenceScheduler {
 private final IClientProfileRepository clients;
 private final ProfessionalOperationalIntelligenceService intelligence;
 private final MeterRegistry metrics;
 private final AtomicBoolean running=new AtomicBoolean(false);
 @Value("${app.professional-operational.batch-size:50}") private int batchSize;

 @Scheduled(fixedDelayString="${app.professional-operational.refresh-ms:1800000}")
 public void refresh(){
  if(!running.compareAndSet(false,true)) return;
  try{
   int safe=Math.max(1,Math.min(batchSize,200));
   var ids=clients.findAllActiveIds();
   ids.stream().limit(safe).forEach(id->{try{intelligence.generate(id);metrics.counter("professional.operational.refresh","result","success").increment();}catch(Exception ignored){metrics.counter("professional.operational.refresh","result","failure").increment();}});
  }finally{running.set(false);}
 }
}